package com.pona.inventory.infrastructure.persistence.entity

import com.pona.inventory.domain.model.InventoryOrderStatus
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes

@Entity
@Table(name = "inventory_order")
class InventoryOrderEntity(
    @Id
    val orderId: Long,
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    val status: InventoryOrderStatus,
)
