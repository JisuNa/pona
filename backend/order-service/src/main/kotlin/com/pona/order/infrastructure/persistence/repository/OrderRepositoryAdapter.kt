package com.pona.order.infrastructure.persistence.repository

import com.pona.order.domain.exception.DuplicateOrderException
import com.pona.order.domain.model.Order
import com.pona.order.domain.model.OrderDetail
import com.pona.order.domain.model.OrderStatus
import com.pona.order.domain.model.OrderSummary
import com.pona.order.domain.repository.OrderRepository
import com.pona.order.domain.vo.IdempotencyKey
import com.pona.order.infrastructure.persistence.entity.OrderEntity
import com.pona.order.infrastructure.persistence.entity.OrderShippingAddressEntity
import jakarta.persistence.EntityManager
import org.hibernate.exception.ConstraintViolationException
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
class OrderRepositoryAdapter(
    private val entityManager: EntityManager,
) : OrderRepository {
    @Transactional(readOnly = true)
    override fun findByIdempotencyKey(memberId: Long, idempotencyKey: IdempotencyKey): OrderDetail? {
        val order = entityManager
            .createQuery(
                "SELECT o FROM OrderEntity o WHERE o.memberId = :memberId AND o.idempotencyKey = :idempotencyKey",
                OrderEntity::class.java,
            )
            .setParameter("memberId", memberId)
            .setParameter("idempotencyKey", idempotencyKey.value.toString())
            .resultList
            .firstOrNull() ?: return null
        val address = entityManager.find(OrderShippingAddressEntity::class.java, order.id)
        return OrderDetail(order.toDomain(), order.items.map { it.toDomain() }, address.toDomain())
    }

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

    private companion object {
        const val IDEMPOTENCY_KEY_CONSTRAINT = "uk_order_member_id_idempotency_key"
    }
}
