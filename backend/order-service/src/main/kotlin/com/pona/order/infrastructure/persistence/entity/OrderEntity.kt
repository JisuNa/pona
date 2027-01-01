package com.pona.order.infrastructure.persistence.entity

import com.pona.order.domain.model.Order
import com.pona.order.domain.model.OrderStatus
import com.pona.order.domain.model.OrderSummary
import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OrderBy
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant

@Entity
@Table(name = "`order`")
class OrderEntity(
    val memberId: Long,
    val idempotencyKey: String,
    val totalAmount: Long,
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    val status: OrderStatus,
    val paymentExpiresAt: Instant,
    val createdAt: Instant,
    @ElementCollection
    @CollectionTable(name = "order_item", joinColumns = [JoinColumn(name = "order_id")])
    @OrderBy("skuId")
    val items: List<OrderItemEmbeddable>,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    var paymentId: Long? = null
        protected set

    @Column(insertable = false, updatable = false)
    var updatedAt: Instant? = null
        protected set

    fun toDomain(): OrderSummary = OrderSummary(checkNotNull(id), status, totalAmount, paymentExpiresAt, createdAt)

    companion object {
        fun from(order: Order): OrderEntity = OrderEntity(
            order.memberId,
            order.idempotencyKey.value.toString(),
            order.totalAmount,
            OrderStatus.STOCK_PENDING,
            order.paymentExpiresAt,
            order.createdAt,
            order.items.map { OrderItemEmbeddable.from(it) },
        )
    }
}
