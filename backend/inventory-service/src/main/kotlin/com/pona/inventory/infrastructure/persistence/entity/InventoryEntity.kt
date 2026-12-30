package com.pona.inventory.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "inventory")
class InventoryEntity(
    @Id
    val skuId: Long,
    @Column(columnDefinition = "int unsigned")
    val quantity: Long,
)
