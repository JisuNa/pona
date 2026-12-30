package com.pona.order

import com.pona.order.interfaces.scheduler.OrderStockScheduler
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@MockitoBean(types = [OrderStockScheduler::class])
class OrderReadIntegrationTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val jdbcTemplate: JdbcTemplate,
) {
    @BeforeEach
    fun setUp() {
        listOf("order_shipping_address", "order_item", "`order`").forEach { jdbcTemplate.update("DELETE FROM $it") }
        jdbcTemplate.update(
            """
            INSERT INTO `order` (id, member_id, idempotency_key, total_amount, status, payment_expires_at, created_at)
            VALUES (1, 1, 'key-1', 1000, 'PAID', '2026-11-30 15:14:59.999999', '2026-11-30 14:59:59.999999'),
                   (2, 1, 'key-2', 41000, 'PAID', '2026-11-30 15:15:00', '2026-11-30 15:00:00'),
                   (3, 1, 'key-3', 1000, 'PENDING_PAYMENT', '2026-12-01 15:14:59.999999', '2026-12-01 14:59:59.999999'),
                   (4, 1, 'key-4', 1000, 'PENDING_PAYMENT', '2999-01-01 00:00:00', '2026-12-01 15:00:00'),
                   (5, 2, 'key-5', 1000, 'PAID', '2026-12-01 00:15:00', '2026-12-01 00:00:00')
            """,
        )
        jdbcTemplate.update(
            """
            INSERT INTO order_item (order_id, sku_id, sku_code, product_id, product_name, product_image_url,
                                    brand_id, brand_name, selected_options, unit_price, quantity)
            VALUES (2, 42, 'SKU-42', 9, '쿠션', NULL, 1, '포나', '[{"name": "색상", "value": "01호"}]', 18000, 2),
                   (2, 7, 'SKU-7', 3, '립밤', 'https://cdn.pona.com/3.png', 1, '포나', '[]', 5000, 1),
                   (1, 8, 'SKU-8', 3, '립밤', NULL, 1, '포나', '[]', 1000, 1),
                   (3, 7, 'SKU-7', 3, '립밤', NULL, 1, '포나', '[]', 1000, 1),
                   (4, 7, 'SKU-7', 3, '립밤', NULL, 1, '포나', '[]', 1000, 1),
                   (5, 7, 'SKU-7', 3, '립밤', NULL, 1, '포나', '[]', 1000, 1)
            """,
        )
        jdbcTemplate.update(
            """
            INSERT INTO order_shipping_address (order_id, recipient_name, recipient_phone, postal_code, address)
            SELECT id, '홍길동', '010-0000-0000', '04524', '서울특별시 중구 세종대로 110' FROM `order`
            """,
        )
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = '|',
        value = [
            "''                            | 4,3,2,1",
            "from=2026-12-01&to=2026-12-01 | 3,2",
            "from=2026-12-01               | 4,3,2",
            "to=2026-11-30                 | 1",
            "from=1000-01-01&to=9999-12-31 | 4,3,2,1",
            "from=2027-01-01               | ''",
        ],
    )
    fun `한국 시간 기준 주문일로 내 주문만 최신순으로 조회한다`(query: String, expected: String) {
        val ids = expected.split(",").filter { it.isNotEmpty() }.map { it.toInt() }

        list(query).andExpect {
            status { isOk() }
            jsonPath("$.data.items[*].id") { value(ids) }
            jsonPath("$.data.totalElements") { value(ids.size) }
        }
    }

    @Test
    fun `페이지마다 주문 요약과 대표 상품, 상품 종류 수를 반환한다`() {
        list("page=1&size=2").andExpect {
            content {
                json(
                    """
                    {"code": "200.1", "message": "ok", "data": {
                      "items": [
                        {"id": 2, "status": "PAID", "totalAmount": 41000,
                          "paymentExpiresAt": "2026-11-30T15:15:00Z", "createdAt": "2026-11-30T15:00:00Z",
                          "representativeProductName": "립밤",
                          "representativeProductImageUrl": "https://cdn.pona.com/3.png", "itemCount": 2},
                        {"id": 1, "status": "PAID", "totalAmount": 1000,
                          "paymentExpiresAt": "2026-11-30T15:14:59.999999Z", "createdAt": "2026-11-30T14:59:59.999999Z",
                          "representativeProductName": "립밤", "representativeProductImageUrl": null, "itemCount": 1}
                      ],
                      "page": 1, "size": 2, "totalElements": 4, "totalPages": 2
                    }}
                    """,
                    JsonCompareMode.STRICT,
                )
            }
        }
    }

    @Test
    fun `기한이 지난 결제 대기 주문은 목록과 상세에서 만료로 표시한다`() {
        jdbcTemplate.update("UPDATE `order` SET payment_expires_at = '2026-01-01 00:00:00' WHERE id = 3")

        list("size=2").andExpect {
            jsonPath("$.data.items[0].status") { value("PENDING_PAYMENT") }
            jsonPath("$.data.items[1].status") { value("EXPIRED") }
        }
        detail(3).andExpect { jsonPath("$.data.status") { value("EXPIRED") } }
        detail(4).andExpect { jsonPath("$.data.status") { value("PENDING_PAYMENT") } }
    }

    @Test
    fun `주문 상세에 주문 상품과 배송지를 반환한다`() {
        detail(2).andExpect {
            status { isOk() }
            content {
                json(
                    """
                    {"code": "200.1", "message": "ok", "data": {
                      "id": 2, "status": "PAID", "totalAmount": 41000,
                      "paymentExpiresAt": "2026-11-30T15:15:00Z", "createdAt": "2026-11-30T15:00:00Z",
                      "items": [
                        {"skuId": 7, "productId": 3, "productName": "립밤",
                          "productImageUrl": "https://cdn.pona.com/3.png", "brandId": 1, "brandName": "포나",
                          "selectedOptions": [], "unitPrice": 5000, "quantity": 1},
                        {"skuId": 42, "productId": 9, "productName": "쿠션", "productImageUrl": null,
                          "brandId": 1, "brandName": "포나",
                          "selectedOptions": [{"name": "색상", "value": "01호"}], "unitPrice": 18000, "quantity": 2}
                      ],
                      "shippingAddress": {"recipientName": "홍길동", "recipientPhone": "010-0000-0000",
                        "postalCode": "04524", "address": "서울특별시 중구 세종대로 110", "addressDetail": null}
                    }}
                    """,
                    JsonCompareMode.STRICT,
                )
            }
        }
    }

    @ParameterizedTest
    @ValueSource(longs = [5, 999])
    fun `다른 회원의 주문이나 없는 주문은 404를 반환한다`(orderId: Long) {
        detail(orderId).andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("ORDER_NOT_FOUND") }
        }
    }

    private fun list(query: String): ResultActionsDsl = mockMvc.get("/orders?$query") { header("X-Member-Id", "1") }

    private fun detail(orderId: Long): ResultActionsDsl = mockMvc.get("/orders/$orderId") { header("X-Member-Id", "1") }

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val mysql = MySQLContainer("mysql:8.4.13").withDatabaseName("order")
    }
}
