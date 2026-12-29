package com.pona.inventory.infrastructure.persistence.repository

import com.pona.inventory.domain.exception.BaseException
import com.pona.inventory.domain.exception.ErrorCode
import com.pona.inventory.domain.model.InventoryChange
import com.pona.inventory.domain.model.OrderItems
import com.pona.inventory.domain.repository.InventoryRepository
import org.springframework.dao.DuplicateKeyException
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.queryForObject
import org.springframework.stereotype.Repository

@Repository
class InventoryRepositoryAdapter(
    private val jdbc: JdbcTemplate,
) : InventoryRepository {
    override fun saveIfAbsent(skuId: Long, quantity: Int): Boolean = try {
        jdbc.update("INSERT INTO inventory (sku_id, quantity) VALUES (?, ?)", skuId, quantity)
        true
    } catch (_: DuplicateKeyException) {
        false
    }

    override fun findInitialQuantity(skuId: Long): Int = checkNotNull(
        jdbc.queryForObject<Int>(
            "SELECT quantity_change FROM inventory_change WHERE sku_id = ? AND reason = ? LIMIT 1 FOR SHARE",
            skuId,
            InventoryChange.Reason.INITIAL.name,
        ),
    )

    override fun decreaseAllOrNone(items: List<OrderItems.Item>): Boolean {
        jdbc.execute("SAVEPOINT before_decrease")
        val failed = items.firstOrNull { !decrease(it) } ?: return true
        if (!exists(failed.skuId)) throw BaseException(ErrorCode.INVENTORY_NOT_READY)
        jdbc.execute("ROLLBACK TO SAVEPOINT before_decrease")
        return false
    }

    override fun increase(skuId: Long, quantity: Int) {
        val updated = jdbc.update("UPDATE inventory SET quantity = quantity + ? WHERE sku_id = ?", quantity, skuId)
        check(updated == 1) { "SKU ${skuId}의 재고가 없습니다" }
    }

    override fun findOrderChanges(orderId: Long): List<InventoryChange> = jdbc.query(
        "SELECT sku_id, quantity_change FROM inventory_change WHERE order_id = ? AND reason = ? ORDER BY sku_id",
        { rs, _ ->
            InventoryChange(
                rs.getLong("sku_id"),
                orderId,
                InventoryChange.Reason.ORDER,
                rs.getInt("quantity_change"),
            )
        },
        orderId,
        InventoryChange.Reason.ORDER.name,
    )

    override fun saveChangeAndSoldOut(change: InventoryChange) {
        jdbc.update(
            "INSERT INTO inventory_change (sku_id, order_id, reason, quantity_change) VALUES (?, ?, ?, ?)",
            change.skuId,
            change.orderId,
            change.reason.name,
            change.quantityChange,
        )
        jdbc.update(
            """
            INSERT INTO sold_out_outbox (sku_id, sold_out)
            SELECT sku_id, quantity = 0 FROM inventory
            WHERE sku_id = ? AND 0 IN (quantity, quantity - ?)
            """,
            change.skuId,
            change.quantityChange,
        )
    }

    private fun decrease(item: OrderItems.Item): Boolean = jdbc.update(
        "UPDATE inventory SET quantity = quantity - ? WHERE sku_id = ? AND quantity >= ?",
        item.quantity,
        item.skuId,
        item.quantity,
    ) == 1

    private fun exists(skuId: Long): Boolean = checkNotNull(
        jdbc.queryForObject<Boolean>("SELECT EXISTS (SELECT 1 FROM inventory WHERE sku_id = ? FOR SHARE)", skuId),
    )
}
