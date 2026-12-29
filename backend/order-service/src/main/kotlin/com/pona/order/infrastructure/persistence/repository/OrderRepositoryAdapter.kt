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
import jakarta.persistence.EntityManager
import org.hibernate.exception.ConstraintViolationException
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Repository
class OrderRepositoryAdapter(
    private val entityManager: EntityManager,
) : OrderRepository {
    @Transactional(readOnly = true)
    override fun findAll(memberId: Long, from: Instant?, until: Instant?, query: PageQuery): PageResult<OrderListItem> {
        val parameters = listOfNotNull("memberId" to memberId, from?.let { "from" to it }, until?.let { "until" to it })
        val where = listOfNotNull(
            "o.memberId = :memberId",
            from?.let { "o.createdAt >= :from" },
            until?.let { "o.createdAt < :until" },
        ).joinToString(" AND ")
        val orders = entityManager
            .createQuery("SELECT o FROM OrderEntity o WHERE $where ORDER BY o.id DESC", OrderEntity::class.java)
            .apply { parameters.forEach { (name, value) -> setParameter(name, value) } }
            .setFirstResult(query.page * query.size)
            .setMaxResults(query.size)
            .resultList
            .map { it.toDomain() }
        val total = entityManager
            .createQuery("SELECT COUNT(o) FROM OrderEntity o WHERE $where", Long::class.javaObjectType)
            .apply { parameters.forEach { (name, value) -> setParameter(name, value) } }
            .singleResult
        val representatives = findRepresentatives(orders.map { it.id })
        val items = orders.map {
            val representative = representatives.getValue(it.id)
            OrderListItem(it, representative.productName, representative.productImageUrl, representative.itemCount)
        }
        return PageResult(items, query, total)
    }

    @Transactional(readOnly = true)
    override fun findById(memberId: Long, id: Long): OrderDetail? = entityManager
        .createQuery("SELECT o FROM OrderEntity o WHERE o.id = :id AND o.memberId = :memberId", OrderEntity::class.java)
        .setParameter("id", id)
        .setParameter("memberId", memberId)
        .resultList
        .firstOrNull()
        ?.let { toDetail(it) }

    @Transactional(readOnly = true)
    override fun findByIdempotencyKey(memberId: Long, idempotencyKey: IdempotencyKey): OrderDetail? = entityManager
        .createQuery(
            "SELECT o FROM OrderEntity o WHERE o.memberId = :memberId AND o.idempotencyKey = :idempotencyKey",
            OrderEntity::class.java,
        )
        .setParameter("memberId", memberId)
        .setParameter("idempotencyKey", idempotencyKey.value.toString())
        .resultList
        .firstOrNull()
        ?.let { toDetail(it) }

    @Transactional
    override fun save(order: Order): OrderSummary {
        val entity = OrderEntity.from(order)
        try {
            entityManager.persist(entity)
        } catch (e: ConstraintViolationException) {
            throw if (e.constraintName?.substringAfterLast('.') == IDEMPOTENCY_KEY_CONSTRAINT) DuplicateOrderException(e) else e
        }
        entityManager.persist(OrderShippingAddressEntity.of(checkNotNull(entity.id), order.shippingAddress))
        return entity.toDomain()
    }

    @Transactional
    override fun updateStatus(id: Long, from: OrderStatus, to: OrderStatus): Boolean = entityManager
        .createQuery("UPDATE OrderEntity o SET o.status = :to WHERE o.id = :id AND o.status = :from")
        .setParameter("to", to)
        .setParameter("id", id)
        .setParameter("from", from)
        .executeUpdate() == 1

    private fun toDetail(order: OrderEntity): OrderDetail {
        val address = entityManager.find(OrderShippingAddressEntity::class.java, order.id)
        return OrderDetail(order.toDomain(), order.items.map { it.toDomain() }, address.toDomain())
    }

    private fun findRepresentatives(orderIds: List<Long>): Map<Long, Representative> {
        if (orderIds.isEmpty()) return emptyMap()
        return entityManager
            .createQuery(
                """
                SELECT o.id, i.productName, i.productImageUrl, SIZE(o.items)
                FROM OrderEntity o JOIN o.items i
                WHERE o.id IN :orderIds AND i.skuId = (SELECT MIN(item.skuId) FROM o.items item)
                """,
                Representative::class.java,
            )
            .setParameter("orderIds", orderIds)
            .resultList
            .associateBy { it.orderId }
    }

    private data class Representative(
        val orderId: Long,
        val productName: String,
        val productImageUrl: String?,
        val itemCount: Int,
    )

    private companion object {
        const val IDEMPOTENCY_KEY_CONSTRAINT = "uk_order_member_id_idempotency_key"
    }
}
