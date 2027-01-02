package com.pona.order.infrastructure.persistence.repository

import com.pona.order.domain.exception.DuplicateOrderException
import com.pona.order.domain.model.Order
import com.pona.order.domain.model.OrderDetail
import com.pona.order.domain.model.OrderListItem
import com.pona.order.domain.model.OrderPayment
import com.pona.order.domain.model.OrderStatus
import com.pona.order.domain.model.OrderSummary
import com.pona.order.domain.model.PageQuery
import com.pona.order.domain.model.PageResult
import com.pona.order.domain.model.StockItem
import com.pona.order.domain.repository.OrderRepository
import com.pona.order.domain.vo.IdempotencyKey
import com.pona.order.infrastructure.persistence.entity.OrderEntity
import com.pona.order.infrastructure.persistence.entity.OrderShippingAddressEntity
import com.pona.order.infrastructure.persistence.entity.QOrderEntity.Companion.orderEntity
import com.pona.order.infrastructure.persistence.entity.QOrderItemEmbeddable
import com.querydsl.core.Tuple
import com.querydsl.core.types.dsl.Expressions
import com.querydsl.jpa.JPAExpressions
import com.querydsl.jpa.impl.JPAQueryFactory
import jakarta.persistence.LockModeType
import org.hibernate.exception.ConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Repository
class OrderRepositoryAdapter(
    private val queryFactory: JPAQueryFactory,
    private val orderJpaRepository: OrderJpaRepository,
    private val orderShippingAddressJpaRepository: OrderShippingAddressJpaRepository,
) : OrderRepository {
    @Transactional(readOnly = true)
    override fun findAll(memberId: Long, from: Instant?, until: Instant?, query: PageQuery): PageResult<OrderListItem> {
        val conditions = arrayOf(
            orderEntity.memberId.eq(memberId),
            from?.let { orderEntity.createdAt.goe(it) },
            until?.let { orderEntity.createdAt.lt(it) },
        )
        val orders = queryFactory.selectFrom(orderEntity)
            .where(*conditions)
            .orderBy(orderEntity.id.desc())
            .offset(query.page.toLong() * query.size)
            .limit(query.size.toLong())
            .fetch()
            .map { it.toDomain() }
        val total = queryFactory.select(orderEntity.count()).from(orderEntity).where(*conditions).fetchOne() ?: 0
        val representatives = findRepresentatives(orders.map { it.id })
        val items = orders.map {
            val representative = representatives.getValue(it.id)
            OrderListItem(
                it,
                checkNotNull(representative.get(representativeItem.productName)),
                representative.get(representativeItem.productImageUrl),
                checkNotNull(representative.get(orderEntity.items.size())),
            )
        }
        return PageResult(items, query, total)
    }

    @Transactional(readOnly = true)
    override fun findById(memberId: Long, id: Long): OrderDetail? = queryFactory.selectFrom(orderEntity)
        .where(orderEntity.id.eq(id), orderEntity.memberId.eq(memberId))
        .fetchOne()
        ?.let { toDetail(it) }

    @Transactional(readOnly = true)
    override fun findByIdempotencyKey(memberId: Long, idempotencyKey: IdempotencyKey): OrderDetail? = queryFactory
        .selectFrom(orderEntity)
        .where(orderEntity.memberId.eq(memberId), orderEntity.idempotencyKey.eq(idempotencyKey.value.toString()))
        .fetchOne()
        ?.let { toDetail(it) }

    override fun findPaymentForUpdate(id: Long): OrderPayment? = queryFactory
        .select(orderEntity.status, orderEntity.paymentId, orderEntity.paymentExpiresAt)
        .from(orderEntity)
        .where(orderEntity.id.eq(id))
        .setLockMode(LockModeType.PESSIMISTIC_WRITE)
        .fetchOne()
        ?.let {
            OrderPayment(
                id,
                checkNotNull(it.get(orderEntity.status)),
                it.get(orderEntity.paymentId),
                checkNotNull(it.get(orderEntity.paymentExpiresAt)),
            )
        }

    override fun findStockItems(id: Long): List<StockItem> = queryFactory.select(item.skuId, item.quantity)
        .from(orderEntity)
        .join(orderEntity.items, item)
        .where(orderEntity.id.eq(id))
        .fetch()
        .map { StockItem(checkNotNull(it.get(item.skuId)), checkNotNull(it.get(item.quantity))) }

    override fun findExpiredIds(now: Instant, limit: Long): List<Long> = queryFactory.select(orderEntity.id)
        .from(orderEntity)
        .where(orderEntity.status.`in`(EXPIRABLE_STATUSES), orderEntity.paymentExpiresAt.loe(now))
        .orderBy(orderEntity.paymentExpiresAt.asc(), orderEntity.id.asc())
        .limit(limit)
        .fetch()
        .filterNotNull()

    override fun findRetryableIds(status: OrderStatus, expiresAfter: Instant?, limit: Long): List<Long> = queryFactory
        .select(orderEntity.id)
        .from(orderEntity)
        .where(
            orderEntity.status.eq(status),
            orderEntity.updatedAt.loe(retryBefore),
            expiresAfter?.let { orderEntity.paymentExpiresAt.gt(it) },
        )
        .orderBy(orderEntity.updatedAt.asc(), orderEntity.id.asc())
        .limit(limit)
        .fetch()
        .filterNotNull()

    @Transactional
    override fun save(order: Order): OrderSummary {
        val entity = try {
            orderJpaRepository.save(OrderEntity.from(order))
        } catch (e: DataIntegrityViolationException) {
            val constraintName = (e.cause as? ConstraintViolationException)?.constraintName?.substringAfterLast('.')
            throw if (constraintName == IDEMPOTENCY_KEY_CONSTRAINT) DuplicateOrderException(e) else e
        }
        orderShippingAddressJpaRepository.save(OrderShippingAddressEntity.from(checkNotNull(entity.id), order.shippingAddress))
        return entity.toDomain()
    }

    @Transactional
    override fun updateStatus(id: Long, from: OrderStatus, to: OrderStatus, expiresAfter: Instant?): Boolean = queryFactory
        .update(orderEntity)
        .set(orderEntity.status, to)
        .where(
            orderEntity.id.eq(id),
            orderEntity.status.eq(from),
            expiresAfter?.let { orderEntity.paymentExpiresAt.gt(it) },
        )
        .execute() == 1L

    @Transactional
    override fun updatePayment(payment: OrderPayment) {
        queryFactory.update(orderEntity)
            .set(orderEntity.status, payment.status)
            .set(orderEntity.paymentId, payment.paymentId)
            .where(orderEntity.id.eq(payment.orderId))
            .execute()
    }

    @Transactional
    override fun updateExpiredToRestorePending(id: Long, now: Instant): Boolean = queryFactory.update(orderEntity)
        .set(orderEntity.status, OrderStatus.RESTORE_PENDING)
        .where(
            orderEntity.id.eq(id),
            orderEntity.status.`in`(EXPIRABLE_STATUSES),
            orderEntity.paymentExpiresAt.loe(now),
        )
        .execute() == 1L

    @Transactional
    override fun claimRetry(id: Long, status: OrderStatus, expiresAfter: Instant?): Boolean = queryFactory
        .update(orderEntity)
        .set(orderEntity.updatedAt, databaseNow)
        .where(
            orderEntity.id.eq(id),
            orderEntity.status.eq(status),
            orderEntity.updatedAt.loe(retryBefore),
            expiresAfter?.let { orderEntity.paymentExpiresAt.gt(it) },
        )
        .execute() == 1L

    private fun toDetail(order: OrderEntity): OrderDetail {
        val address = orderShippingAddressJpaRepository.findById(checkNotNull(order.id)).orElseThrow()
        return OrderDetail(order.toDomain(), order.items.map { it.toDomain() }, address.toDomain())
    }

    private fun findRepresentatives(orderIds: List<Long>): Map<Long, Tuple> {
        if (orderIds.isEmpty()) return emptyMap()
        return queryFactory
            .select(
                orderEntity.id,
                representativeItem.productName,
                representativeItem.productImageUrl,
                orderEntity.items.size(),
            )
            .from(orderEntity)
            .join(orderEntity.items, representativeItem)
            .where(
                orderEntity.id.`in`(orderIds),
                representativeItem.skuId.eq(
                    JPAExpressions.select(item.skuId.min()).from(orderEntity.items, item),
                ),
            )
            .fetch()
            .associateBy { checkNotNull(it.get(orderEntity.id)) }
    }

    private companion object {
        const val IDEMPOTENCY_KEY_CONSTRAINT = "uk_order_member_id_idempotency_key"
        val representativeItem = QOrderItemEmbeddable("representativeItem")
        val item = QOrderItemEmbeddable("item")
        val EXPIRABLE_STATUSES = listOf(OrderStatus.STOCK_PENDING, OrderStatus.PENDING_PAYMENT)
        val databaseNow = Expressions.dateTimeTemplate(Instant::class.java, "current_timestamp")
        val retryBefore =
            Expressions.dateTimeTemplate(Instant::class.java, "timestampadd(second, -5, current_timestamp)")
    }
}
