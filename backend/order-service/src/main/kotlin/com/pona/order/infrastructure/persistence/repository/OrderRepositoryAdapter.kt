package com.pona.order.infrastructure.persistence.repository

import com.pona.order.domain.exception.DuplicateOrderException
import com.pona.order.domain.model.Order
import com.pona.order.domain.model.OrderDetail
import com.pona.order.domain.model.OrderListItem
import com.pona.order.domain.model.OrderStatus
import com.pona.order.domain.model.OrderSummary
import com.pona.order.domain.model.PageQuery
import com.pona.order.domain.model.PageResult
import com.pona.order.domain.repository.OrderRepository
import com.pona.order.domain.vo.IdempotencyKey
import com.pona.order.infrastructure.persistence.entity.OrderEntity
import com.pona.order.infrastructure.persistence.entity.OrderShippingAddressEntity
import com.pona.order.infrastructure.persistence.entity.QOrderEntity.Companion.orderEntity
import com.pona.order.infrastructure.persistence.entity.QOrderItemEmbeddable
import com.querydsl.core.Tuple
import com.querydsl.jpa.JPAExpressions
import com.querydsl.jpa.impl.JPAQueryFactory
import jakarta.persistence.EntityManager
import org.hibernate.exception.ConstraintViolationException
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Repository
class OrderRepositoryAdapter(
    private val queryFactory: JPAQueryFactory,
    private val entityManager: EntityManager,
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

    @Transactional
    override fun save(order: Order): OrderSummary {
        val entity = OrderEntity.from(order)
        try {
            entityManager.persist(entity)
        } catch (e: ConstraintViolationException) {
            throw if (e.constraintName?.substringAfterLast('.') == IDEMPOTENCY_KEY_CONSTRAINT) DuplicateOrderException(e) else e
        }
        entityManager.persist(OrderShippingAddressEntity.from(checkNotNull(entity.id), order.shippingAddress))
        return entity.toDomain()
    }

    @Transactional
    override fun updateStatus(id: Long, from: OrderStatus, to: OrderStatus): Boolean = queryFactory.update(orderEntity)
        .set(orderEntity.status, to)
        .where(orderEntity.id.eq(id), orderEntity.status.eq(from))
        .execute() == 1L

    private fun toDetail(order: OrderEntity): OrderDetail {
        val address = entityManager.find(OrderShippingAddressEntity::class.java, order.id)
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
    }
}
