package com.pona.product

import com.jayway.jsonpath.JsonPath
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.request
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer

@SpringBootTest(properties = ["spring.jpa.hibernate.ddl-auto=validate"])
@AutoConfigureMockMvc
@Testcontainers
class CategoryAdminIntegrationTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val jdbcTemplate: JdbcTemplate,
) {
    @BeforeEach
    fun setUp() {
        listOf(
            "product_sku_option_values", "product_skus", "product_option_values", "product_option_groups", "products",
        ).forEach { jdbcTemplate.update("DELETE FROM $it") }
        jdbcTemplate.update("DELETE FROM categories ORDER BY id DESC")
        jdbcTemplate.update("DELETE FROM brands")
        jdbcTemplate.update("INSERT INTO brands (id, name, description) VALUES (1, '브랜드', '설명')")
        jdbcTemplate.update(
            """
            INSERT INTO categories (id, parent_id, name, sort_order)
            VALUES (1, NULL, '메이크업', 0), (10, 1, '베이스', 0), (100, 10, '쿠션', 0), (20, NULL, '향수', 1)
            """,
        )
    }

    @Test
    fun `최상위와 하위 카테고리를 등록한다`() {
        val root = create(null, "스킨케어", 3).id()
        val child = create(root, "토너", 1).id()
        assertEquals(listOf(null, "스킨케어", 3L), row(root))
        assertEquals(listOf(root, "토너", 1L), row(child))
        send(HttpMethod.POST, "/admin/categories", """{"name": "${"😀".repeat(50)}", "sortOrder": 0}""").andExpect { status { isOk() } }
    }

    @Test
    fun `카테고리 입력값이 올바르지 않으면 400이다`() {
        listOf(
            "",
            "{",
            "{}",
            """{"name": "토너"}""",
            """{"sortOrder": 0}""",
            """{"name": null, "sortOrder": 0}""",
            """{"name": 123, "sortOrder": 0}""",
            """{"name": 1.5, "sortOrder": 0}""",
            """{"name": true, "sortOrder": 0}""",
            """{"name": "", "sortOrder": 0}""",
            """{"name": "  ", "sortOrder": 0}""",
            """{"name": "${"가".repeat(51)}", "sortOrder": 0}""",
            """{"name": "토너", "sortOrder": -1}""",
            """{"name": "토너", "sortOrder": 1.5}""",
            """{"name": "토너", "sortOrder": 2147483648}""",
            """{"name": "토너", "sortOrder": "0"}""",
            """{"name": "토너", "sortOrder": 0, "parentId": "abc"}""",
            """{"name": "토너", "sortOrder": 0, "parentId": ""}""",
            """{"name": "토너", "sortOrder": 0, "parentId": "1"}""",
        ).forEach {
            send(HttpMethod.POST, "/admin/categories", it).expectInvalid()
            send(HttpMethod.PUT, "/admin/categories/1", it).expectInvalid()
        }
        send(HttpMethod.PUT, "/admin/categories/abc", body(null, "토너")).expectInvalid()
        send(HttpMethod.DELETE, "/admin/categories/abc").expectInvalid()
    }

    @Test
    fun `없는 카테고리는 404이다`() {
        create(999, "토너").expectError(404, "CATEGORY_NOT_FOUND")
        update(999, null, "토너").expectError(404, "CATEGORY_NOT_FOUND")
        update(20, 999, "향수").expectError(404, "CATEGORY_NOT_FOUND")
        send(HttpMethod.DELETE, "/admin/categories/999").expectError(404, "CATEGORY_NOT_FOUND")
    }

    @Test
    fun `상위로 지정할 수 없는 카테고리는 이유와 함께 409이다`() {
        insertProduct(20)
        val depth = "카테고리는 하위까지 합쳐 3단계를 넘을 수 없습니다"
        val cycle = "자기 자신이나 자기 하위 카테고리 아래로 옮길 수 없습니다"
        val hasProduct = "상품이 있는 카테고리는 상위 카테고리로 지정할 수 없습니다"
        jdbcTemplate.update("INSERT INTO categories (id, parent_id, name, sort_order) VALUES (30, NULL, '바디', 2), (31, 30, '로션', 0)")
        create(100, "4단계").expectError(409, "INVALID_CATEGORY_PARENT", depth)
        create(20, "하위").expectError(409, "INVALID_CATEGORY_PARENT", hasProduct)
        update(1, 1, "메이크업").expectError(409, "INVALID_CATEGORY_PARENT", cycle)
        update(1, 100, "메이크업").expectError(409, "INVALID_CATEGORY_PARENT", cycle)
        update(30, 10, "바디").expectError(409, "INVALID_CATEGORY_PARENT", depth)
        update(30, 20, "바디").expectError(409, "INVALID_CATEGORY_PARENT", hasProduct)
    }

    @Test
    fun `같은 상위 카테고리 안에서 이름이 겹치면 409이고 상위가 다르면 허용한다`() {
        create(null, "향수").expectError(409, "DUPLICATE_CATEGORY_NAME")
        create(1, "베이스").expectError(409, "DUPLICATE_CATEGORY_NAME")
        update(20, null, "메이크업").expectError(409, "DUPLICATE_CATEGORY_NAME")
        update(20, 1, "베이스").expectError(409, "DUPLICATE_CATEGORY_NAME")
        create(1, "향수").andExpect { status { isOk() } }
    }

    @Test
    fun `카테고리 이름은 앞뒤 공백을 없앤 뒤 검사하고 저장한다`() {
        val name = "가".repeat(50)
        val id = create(null, "  $name ").id()
        assertEquals(listOf(null, name, 0L), row(id))
        update(id, null, " 바디 ").andExpect { status { isOk() } }
        assertEquals(listOf(null, "바디", 0L), row(id))
        create(null, " 향수 ").expectError(409, "DUPLICATE_CATEGORY_NAME")
        update(id, null, " 향수 ").expectError(409, "DUPLICATE_CATEGORY_NAME")
    }

    @Test
    fun `카테고리의 이름, 순서, 상위를 한 번에 바꾼다`() {
        update(10, 20, "베이스 향", 7).andExpect {
            status { isOk() }
            jsonPath("$.data.id") { value(10) }
        }
        assertEquals(listOf(20L, "베이스 향", 7L), row(10))
        update(10, null, "베이스 향", 7).andExpect { status { isOk() } }
        assertEquals(listOf(null, "베이스 향", 7L), row(10))
        update(10, null, "베이스 향", 7).andExpect { status { isOk() } }
    }

    @Test
    fun `순환이 생긴 카테고리도 최상위로 옮겨 복구할 수 있다`() {
        jdbcTemplate.update("UPDATE categories SET parent_id = 10 WHERE id = 1")
        update(20, 1, "향수").andExpect { status { isOk() } }
        update(1, null, "메이크업").andExpect { status { isOk() } }
        assertEquals(listOf(null, "메이크업", 0L), row(1))
    }

    @Test
    fun `하위 카테고리와 상품이 없을 때만 삭제한다`() {
        insertProduct(20)
        listOf(1, 10, 20).forEach {
            send(HttpMethod.DELETE, "/admin/categories/$it").expectError(409, "CATEGORY_IN_USE")
        }
        send(HttpMethod.DELETE, "/admin/categories/100").andExpect {
            status { isOk() }
            jsonPath("$.code") { value("200.1") }
            jsonPath("$.data") { doesNotExist() }
        }
        send(HttpMethod.DELETE, "/admin/categories/100").expectError(404, "CATEGORY_NOT_FOUND")
    }

    private fun send(method: HttpMethod, path: String, body: String? = null): ResultActionsDsl = mockMvc.request(method, path) {
        if (body != null) {
            contentType = MediaType.APPLICATION_JSON
            content = body
        }
    }

    private fun ResultActionsDsl.expectError(status: Int, code: String, message: String? = null) {
        andExpect {
            status { isEqualTo(status) }
            jsonPath("$.code") { value(code) }
            jsonPath("$.status") { value(status) }
            jsonPath("$.message") { if (message == null) isNotEmpty() else value(message) }
        }
    }

    private fun ResultActionsDsl.expectInvalid() = expectError(400, "INVALID_INPUT")

    private fun ResultActionsDsl.id(): Long =
        JsonPath.parse(andExpect { status { isOk() } }.andReturn().response.contentAsString).read<Number>("$.data.id").toLong()

    private fun body(parentId: Long?, name: String, sortOrder: Int = 0) =
        """{"parentId": $parentId, "name": "$name", "sortOrder": $sortOrder}"""

    private fun create(parentId: Long?, name: String, sortOrder: Int = 0) =
        send(HttpMethod.POST, "/admin/categories", body(parentId, name, sortOrder))

    private fun update(id: Long, parentId: Long?, name: String, sortOrder: Int = 0) =
        send(HttpMethod.PUT, "/admin/categories/$id", body(parentId, name, sortOrder))

    private fun row(id: Long): List<Any?> = jdbcTemplate.queryForMap(
        "SELECT CAST(parent_id AS SIGNED) p, name, CAST(sort_order AS SIGNED) s FROM categories WHERE id = ?", id,
    ).values.toList()

    private fun insertProduct(categoryId: Long) = jdbcTemplate.update(
        "INSERT INTO products (category_id, brand_id, name, description, status) VALUES (?, 1, '상품', '설명', 'ON_SALE')", categoryId,
    )

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val mysql = MySQLContainer("mysql:8.4.13")
    }
}
