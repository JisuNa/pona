package com.pona.inventory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.ResultActionsDsl
import java.sql.Connection
import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class InventoryConcurrencyTest : IntegrationTest() {
    @Test
    fun `여러 주문이 같은 SKU를 동시에 차감해도 재고만큼만 차감한다`() {
        add(11L to 10, 25L to 100)

        val results = concurrently((1..30L).map { { decrease(it, 11L to 1, 25L to 1) } })

        assertEquals(mapOf("200 DECREASED" to 10, "200 REJECTED" to 20), results.groupingBy { it }.eachCount())
        assertEquals(mapOf(11L to 0L, 25L to 90L), quantities())
        assertEquals(listOf(11L to true), soldOuts().drop(2))
        assertConsistent()
    }

    @Test
    fun `같은 주문의 차감이 겹쳐도 한 번만 차감한다`() {
        add(11L to 10)

        val results = concurrently(List(8) { { decrease(1001, 11L to 1) } })

        assertEquals(List(8) { "200 DECREASED" }, results)
        assertEquals(mapOf(11L to 9L), quantities())
        assertConsistent()
    }

    @Test
    fun `차감한 주문의 복구가 겹쳐도 한 번만 복구한다`() {
        add(11L to 1)
        decrease(1001, 11L to 1)

        val results = concurrently(List(8) { { restore(1001) } })

        assertEquals(List(8) { "200 RESTORED" }, results)
        assertEquals(mapOf(11L to 1L), quantities())
        assertEquals(listOf(11L to true, 11L to false), soldOuts().drop(1))
        assertConsistent()
    }

    @Test
    fun `기록이 없는 주문의 복구가 겹쳐도 교착 상태 없이 취소 기록 하나만 남긴다`() {
        val deadlocks = deadlockCount()

        val results = concurrently(List(8) { { restore(1001) } })

        assertEquals(List(8) { "200 CANCELLED" }, results)
        assertEquals(mapOf(1001L to "CANCELLED"), orders())
        assertEquals(deadlocks, deadlockCount())
    }

    @Test
    fun `같은 주문의 차감과 복구가 겹치면 어느 쪽이 먼저여도 재고가 그대로다`() {
        add(11L to 20, 25L to 20)
        val orderIds = 1..20L

        val results = concurrently(orderIds.flatMap { listOf({ decrease(it, 11L to 1, 25L to 1) }, { restore(it) }) })

        val orders = orders()
        results.chunked(2).forEachIndexed { index, (decreased, restored) ->
            when (val status = orders[index + 1L]) {
                "RESTORED" -> assertTrue(decreased in setOf("200 DECREASED", "200 RESTORED"), decreased)
                "CANCELLED" -> assertEquals("200 CANCELLED", decreased)
                else -> error("예상하지 않은 상태: $status")
            }
            assertEquals("200 ${orders[index + 1L]}", restored)
        }
        assertEquals(mapOf(11L to 20L, 25L to 20L), quantities())
        assertConsistent()
    }

    @Test
    fun `SKU 순서가 다른 등록과 차감이 겹쳐도 교착 상태 없이 처리한다`() {
        val initial = (1..20L).map { it to 100 }.toTypedArray()
        val ordered = (1..20L).map { it to 1 }.toTypedArray()
        add(*initial)
        val deadlocks = deadlockCount()

        val results = concurrently(
            (1..10L).flatMap {
                listOf(
                    { decrease(it, *ordered) },
                    { decrease(it + 10, *ordered.reversedArray()) },
                    { add(*initial) },
                    { add(*initial.reversedArray()) },
                )
            },
        )

        assertEquals(mapOf("200 DECREASED" to 20, "200 null" to 20), results.groupingBy { it }.eachCount())
        assertEquals((1..20L).associateWith { 80L }, quantities())
        assertEquals(deadlocks, deadlockCount())
        assertConsistent()
    }

    @Test
    fun `처음 등록하는 SKU를 순서가 다르게 동시에 등록해도 한 번만 저장한다`() {
        val items = (1..20L).map { it to 5 }.toTypedArray()

        val results = concurrently(List(8) { { add(*if (it % 2 == 0) items else items.reversedArray()) } })

        assertEquals(List(8) { "200 null" }, results)
        assertEquals((1..20L).associateWith { 5L }, quantities())
        assertEquals(20, changes().size)
        assertEquals(20, soldOuts().size)
    }

    @Test
    fun `등록을 기다리는 동안 다른 요청이 같은 SKU를 등록하면 그 최초 수량과 비교한다`() {
        add(11L to 10)

        val result = Executors.newSingleThreadExecutor().use { executor ->
            withTransaction { connection ->
                connection.execute("INSERT INTO inventory VALUES (25, 10)")
                connection.execute(
                    "INSERT INTO inventory_change (sku_id, reason, quantity_change) VALUES (25, 'INITIAL', 10)",
                )
                val response = executor.submit(Callable { add(11L to 10, 25L to 10).result() })
                awaitLockWait()
                connection.commit()
                response.get(10, TimeUnit.SECONDS)
            }
        }

        assertEquals("200 null", result)
        assertEquals(listOf("11 - INITIAL 10", "25 - INITIAL 10"), changes())
    }

    @Test
    fun `교착 상태로 롤백되면 새 트랜잭션으로 다시 차감한다`() {
        add(11L to 10, 25L to 10, *(100..200L).map { it to 1 }.toTypedArray())
        val deadlocks = deadlockCount()

        val result = Executors.newSingleThreadExecutor().use { executor ->
            withTransaction { connection ->
                connection.execute("UPDATE inventory SET quantity = quantity + 1 WHERE sku_id >= 25")
                val response = executor.submit(Callable { decrease(1001, 11L to 1, 25L to 1).result() })
                awaitLockWait()
                connection.execute("UPDATE inventory SET quantity = quantity + 1 WHERE sku_id = 11")
                connection.commit()
                response.get(10, TimeUnit.SECONDS)
            }
        }

        assertEquals("200 DECREASED", result)
        assertEquals(deadlocks + 1, deadlockCount())
        assertEquals(mapOf(11L to 10L, 25L to 10L), quantities().filterKeys { it < 100 })
        assertEquals(listOf("11 1001 ORDER -1", "25 1001 ORDER -1"), changes().takeLast(2))
        assertEquals(mapOf(1001L to "DECREASED"), orders())
    }

    @Test
    fun `락을 얻지 못하면 재시도 후 503을 반환하고 아무것도 저장하지 않는다`() {
        add(11L to 10, 13L to 10, 25L to 10)
        decrease(1001, 13L to 1, 25L to 1)
        val before = snapshot()
        val lockWaits = lockWaitCount()

        val results = withTransaction { connection ->
            connection.execute("SELECT * FROM inventory WHERE sku_id = 25 FOR UPDATE")
            concurrently(
                listOf(
                    { add(7L to 5, 25L to 10) },
                    { decrease(1002, 11L to 1, 25L to 1) },
                    { restore(1001) },
                ),
            )
        }

        assertEquals(List(3) { "503 INVENTORY_BUSY" }, results)
        assertEquals(before, snapshot())
        assertEquals(9, lockWaitCount() - lockWaits)
    }

    private fun concurrently(requests: List<() -> ResultActionsDsl>): List<String> {
        val barrier = CyclicBarrier(requests.size)
        return Executors.newFixedThreadPool(requests.size).use { executor ->
            requests.map {
                executor.submit(
                    Callable {
                        barrier.await(10, TimeUnit.SECONDS)
                        it().result()
                    },
                )
            }.map { it.get(30, TimeUnit.SECONDS) }
        }
    }

    private fun ResultActionsDsl.result(): String {
        val response = andReturn().response
        val body = response.contentAsString
        val value = Regex(""""status":"(\w+)"""").find(body) ?: Regex(""""code":"([A-Z_]+)"""").find(body)
        return "${response.status} ${value?.groupValues?.get(1)}"
    }

    private fun assertConsistent() {
        val sums = jdbc.query("SELECT sku_id, SUM(quantity_change) AS total FROM inventory_change GROUP BY sku_id") { rs, _ ->
            rs.getLong("sku_id") to rs.getLong("total")
        }.toMap()
        assertEquals(sums, quantities())
        assertEquals(quantities().mapValues { it.value == 0L }, soldOuts().toMap())
    }

    private fun <T> withTransaction(block: (Connection) -> T): T =
        checkNotNull(jdbc.dataSource).connection.use { connection ->
            connection.autoCommit = false
            try {
                block(connection)
            } finally {
                connection.rollback()
                connection.autoCommit = true
            }
        }

    private fun Connection.execute(sql: String) = createStatement().use { it.execute(sql) }

    private fun awaitLockWait() {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        while (metric("lock_row_lock_current_waits") == 0L) {
            check(System.nanoTime() < deadline) { "락 대기가 시작되지 않았습니다" }
            Thread.sleep(10)
        }
    }

    private fun deadlockCount(): Long = metric("lock_deadlocks")

    private fun lockWaitCount(): Long =
        (jdbc.queryForMap("SHOW GLOBAL STATUS LIKE 'Innodb_row_lock_waits'")["Value"] as String).toLong()

    private fun metric(name: String): Long = checkNotNull(
        jdbc.queryForObject(
            "SELECT count FROM information_schema.innodb_metrics WHERE name = ?",
            Long::class.java,
            name,
        ),
    )
}
