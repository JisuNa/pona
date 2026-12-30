package com.pona.inventory.infrastructure.persistence.entity

import com.pona.inventory.domain.model.InventoryChange
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes

@Entity
@Table(name = "inventory_change")
class InventoryChangeEntity(
    val skuId: Long,
    val orderId: Long?,
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    val reason: InventoryChange.Reason,
    val quantityChange: Int,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    fun toDomain(): InventoryChange = InventoryChange(skuId, orderId, reason, quantityChange)

    companion object {
        fun from(change: InventoryChange): InventoryChangeEntity =
            InventoryChangeEntity(change.skuId, change.orderId, change.reason, change.quantityChange)
    }
}
