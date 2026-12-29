package com.pona.inventory.infrastructure.persistence.repository

import com.pona.inventory.domain.model.InventoryOrderStatus
import com.pona.inventory.domain.repository.InventoryOrderRepository
import org.springframework.dao.DuplicateKeyException
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.queryForObject
import org.springframework.stereotype.Repository

@Repository
class InventoryOrderRepositoryAdapter(
    private val jdbc: JdbcTemplate,
) : InventoryOrderRepository {
    override fun saveDecreasedIfAbsent(orderId: Long): Boolean = try {
        jdbc.update(
            "INSERT INTO inventory_order (order_id, status) VALUES (?, ?)",
            orderId,
            InventoryOrderStatus.DECREASED.name,
        )
        true
    } catch (_: DuplicateKeyException) {
        false
    }

    override fun saveCancelledOrLock(orderId: Long) {
        jdbc.update(
            "INSERT INTO inventory_order (order_id, status) VALUES (?, ?) ON DUPLICATE KEY UPDATE status = status",
            orderId,
            InventoryOrderStatus.CANCELLED.name,
        )
    }

    override fun findStatus(orderId: Long): InventoryOrderStatus = InventoryOrderStatus.valueOf(
        checkNotNull(
            jdbc.queryForObject<String>("SELECT status FROM inventory_order WHERE order_id = ? FOR SHARE", orderId),
        ),
    )

    override fun updateStatus(orderId: Long, from: InventoryOrderStatus, to: InventoryOrderStatus): Boolean = jdbc.update(
        "UPDATE inventory_order SET status = ? WHERE order_id = ? AND status = ?",
        to.name,
        orderId,
        from.name,
    ) == 1
}
