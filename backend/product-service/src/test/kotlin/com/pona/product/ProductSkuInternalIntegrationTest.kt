package com.pona.product

import jakarta.persistence.EntityManagerFactory
import org.hamcrest.Matchers.contains
import org.hamcrest.Matchers.containsInAnyOrder
import org.hibernate.SessionFactory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.post
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer

@SpringBootTest(properties = ["spring.jpa.hibernate.ddl-auto=validate", "spring.jpa.properties.hibernate.generate_statistics=true"])
@AutoConfigureMockMvc
@Testcontainers
class ProductSkuInternalIntegrationTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val jdbcTemplate: JdbcTemplate,
    @Autowired private val entityManagerFactory: EntityManagerFactory,
) {
    @BeforeEach
    fun setUp() {
        listOf(
            "product_sku_option_value", "product_sku", "product_option_value", "product_option_group", "product",
        ).forEach { jdbcTemplate.update("DELETE FROM $it") }
        jdbcTemplate.update("DELETE FROM category ORDER BY id DESC")
        jdbcTemplate.update("DELETE FROM brand")
        jdbcTemplate.update("INSERT INTO brand (id, name, description) VALUES (1, '포나', '설명'), (2, '다른 브랜드', '설명')")
        jdbcTemplate.update("INSERT INTO category (id, parent_id, name, sort_order) VALUES (1, NULL, '메이크업', 0)")
        jdbcTemplate.update(
            """
            INSERT INTO product (id, category_id, brand_id, name, description, image_url, status)
            VALUES (9, 1, 1, '쿠션', '설명', 'https://cdn.pona.com/9.png', 'ON_SALE'),
                   (3, 1, 2, '퍼프', '설명', NULL, 'ON_SALE'),
                   (4, 1, 1, '숨긴 상품', '설명', NULL, 'HIDDEN')
            """,
        )
        jdbcTemplate.update("INSERT INTO product_option_group (id, product_id, name) VALUES (1, 9, '색상'), (2, 9, '용량')")
        jdbcTemplate.update(
            """
            INSERT INTO product_option_value (id, option_group_id, name, sort_order)
            VALUES (1, 2, '15g', 0), (2, 1, '01호', 0), (3, 1, '02호', 1)
            """,
        )
        jdbcTemplate.update(
            """
            INSERT INTO product_sku (id, product_id, sku_code, price, status, stock, option_key)
            VALUES (42, 9, 'CUSHION-01', 18000, 'ON_SALE', 0, '1-2'), (43, 9, 'CUSHION-02', 19000, 'STOPPED', 10, '1-3'),
                   (7, 3, 'PUFF', 5000, 'ON_SALE', 10, ''), (8, 4, 'HIDDEN', 1000, 'ON_SALE', 10, '')
            """,
        )
        jdbcTemplate.update(
            """
            INSERT INTO product_sku_option_value (sku_id, option_group_id, option_value_id)
            VALUES (42, 2, 1), (42, 1, 2), (43, 1, 3), (43, 2, 1)
            """,
        )
    }

    @Test
    fun `존재하는 SKU의 상품, 브랜드, 옵션, 가격, 판매 여부를 반환하고 없는 SKU는 제외한다`() {
        lookup(listOf(42, 43, 7, 8, 99)).andExpect {
            status { isOk() }
            content {
                json(
                    """
                    {
                      "code": "200.1",
                      "message": "ok",
                      "data": {
                        "items": [
                          {
                            "skuId": 42, "onSale": true, "skuCode": "CUSHION-01",
                            "productId": 9, "productName": "쿠션", "productImageUrl": "https://cdn.pona.com/9.png",
                            "brandId": 1, "brandName": "포나",
                            "selectedOptions": [{ "name": "색상", "value": "01호" }, { "name": "용량", "value": "15g" }],
                            "unitPrice": 18000
                          },
                          {
                            "skuId": 43, "onSale": false, "skuCode": "CUSHION-02",
                            "productId": 9, "productName": "쿠션", "productImageUrl": "https://cdn.pona.com/9.png",
                            "brandId": 1, "brandName": "포나",
                            "selectedOptions": [{ "name": "색상", "value": "02호" }, { "name": "용량", "value": "15g" }],
                            "unitPrice": 19000
                          },
                          {
                            "skuId": 7, "onSale": true, "skuCode": "PUFF",
                            "productId": 3, "productName": "퍼프", "productImageUrl": null,
                            "brandId": 2, "brandName": "다른 브랜드",
                            "selectedOptions": [],
                            "unitPrice": 5000
                          },
                          {
                            "skuId": 8, "onSale": false, "skuCode": "HIDDEN",
                            "productId": 4, "productName": "숨긴 상품", "productImageUrl": null,
                            "brandId": 1, "brandName": "포나",
                            "selectedOptions": [],
                            "unitPrice": 1000
                          }
                        ]
                      }
                    }
                    """,
                )
            }
            jsonPath("$.data.items[?(@.skuId == 42)].selectedOptions[*].name") { value(contains("색상", "용량")) }
            jsonPath("$.data.items[0].stock") { doesNotExist() }
        }
    }

    @Test
    fun `모두 없는 SKU이면 빈 배열을 반환한다`() {
        lookup(listOf(98, 99)).andExpect {
            status { isOk() }
            jsonPath("$.code") { value("200.1") }
            jsonPath("$.data.items") { isArray() }
            jsonPath("$.data.items") { isEmpty() }
        }
    }

    @Test
    fun `SKU 수와 관계없이 SELECT를 1회만 실행한다`() {
        val ids = (1001L..1100L).toList()
        ids.forEach { id ->
            jdbcTemplate.update(
                "INSERT INTO product (id, category_id, brand_id, name, description, status) VALUES (?, 1, 1, '상품', '설명', 'ON_SALE')",
                id,
            )
            jdbcTemplate.update("INSERT INTO product_option_group (id, product_id, name) VALUES (?, ?, '색상')", id, id)
            jdbcTemplate.update("INSERT INTO product_option_value (id, option_group_id, name, sort_order) VALUES (?, ?, '01호', 0)", id, id)
            jdbcTemplate.update(
                "INSERT INTO product_sku (id, product_id, sku_code, price, status, stock, option_key) VALUES (?, ?, ?, 1000, 'ON_SALE', 1, ?)",
                id, id, "SKU-$id", "$id",
            )
            jdbcTemplate.update("INSERT INTO product_sku_option_value (sku_id, option_group_id, option_value_id) VALUES (?, ?, ?)", id, id, id)
        }
        val statistics = entityManagerFactory.unwrap(SessionFactory::class.java).statistics
        listOf(ids.take(1), ids).forEach { skuIds ->
            statistics.clear()
            lookup(skuIds).andExpect {
                status { isOk() }
                jsonPath("$.data.items[*].skuId") { value(containsInAnyOrder(*skuIds.map { it.toInt() }.toTypedArray())) }
                jsonPath("$.data.items[*].selectedOptions[*].value") { value(skuIds.map { "01호" }) }
            }
            assertEquals(1, statistics.prepareStatementCount)
        }
    }

    @Test
    fun `읽을 수 없는 요청은 공통 400 응답을 반환한다`() {
        listOf(
            "",
            "{",
            "{}",
            """{"skuIds": null}""",
            """{"skuIds": 1}""",
            """{"skuIds": [null]}""",
            """{"skuIds": ["1"]}""",
            """{"skuIds": [1.5]}""",
        ).forEach { body ->
            lookup(body).andExpect {
                status { isBadRequest() }
                jsonPath("$.code") { value("INVALID_INPUT") }
                jsonPath("$.status") { value(400) }
                jsonPath("$.message") { isNotEmpty() }
            }
        }
    }

    @Test
    fun `SKU ID 목록이 규칙에 맞지 않으면 어긴 규칙을 알려 준다`() {
        mapOf(
            emptyList<Long>() to "SKU ID는 1~100개여야 합니다",
            (1L..101L).toList() to "SKU ID는 1~100개여야 합니다",
            listOf(0L, -1L) to "SKU ID는 1 이상이어야 합니다",
            listOf(1L, 1L) to "SKU ID가 중복되었습니다",
        ).forEach { (skuIds, message) ->
            lookup(skuIds).andExpect {
                status { isBadRequest() }
                jsonPath("$.code") { value("INVALID_INPUT") }
                jsonPath("$.message") { value(message) }
            }
        }
    }

    @Test
    fun `JSON이 아닌 요청은 415 응답을 반환한다`() {
        lookup("""{"skuIds": [42]}""", MediaType.TEXT_PLAIN).andExpect { status { isUnsupportedMediaType() } }
    }

    private fun lookup(skuIds: List<Long>): ResultActionsDsl = lookup("""{"skuIds": $skuIds}""")

    private fun lookup(body: String, type: MediaType = MediaType.APPLICATION_JSON): ResultActionsDsl =
        mockMvc.post("/internal/skus/lookup") {
            contentType = type
            content = body
        }

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val mysql = MySQLContainer("mysql:8.4.13")
    }
}
