package com.pona.product

import org.hamcrest.Matchers.contains
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer

@SpringBootTest(properties = ["spring.jpa.hibernate.ddl-auto=validate"])
@AutoConfigureMockMvc
@Testcontainers
class ProductReadIntegrationTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val jdbc: JdbcTemplate,
) {
    @BeforeEach
    fun setUp() {
        jdbc.update("DELETE FROM product_options")
        jdbc.update("DELETE FROM products")
        jdbc.update("DELETE FROM categories")
        jdbc.update("INSERT INTO categories (id, name, sort_order) VALUES (10, '남성', 0), (20, '여성', 1)")
        insertProduct(1, 10, "기본 셔츠", prices = listOf(15000, 9000))
        insertProduct(2, 20, "면 셔츠", prices = listOf(12000))
        insertProduct(3, 10, "숨겨진 셔츠", status = "HIDDEN")
        insertProduct(4, 10, "100% 면_셔츠!", prices = listOf(30000, 20000, 25000))
        insertProduct(5, 10, "100X 면A셔츠", prices = listOf(0))
    }

    @Test
    fun `인증 없이 판매 중 상품만 최신 식별자 순서와 최저 옵션 가격으로 조회한다`() {
        mockMvc.get("/products").andExpect {
            status { isOk() }
            jsonPath("$.code") { value("200.1") }
            jsonPath("$.message") { value("ok") }
            jsonPath("$.data.items[*].id") { value(contains(5, 4, 2, 1)) }
            jsonPath("$.data.items[*].price") { value(contains(0, 20000, 12000, 9000)) }
            jsonPath("$.data.items[3].categoryId") { value(10) }
            jsonPath("$.data.items[3].name") { value("기본 셔츠") }
            jsonPath("$.data.page") { value(0) }
            jsonPath("$.data.size") { value(20) }
            jsonPath("$.data.totalElements") { value(4) }
            jsonPath("$.data.totalPages") { value(1) }
        }
    }

    @Test
    fun `카테고리와 상품명 부분 검색을 각각 또는 함께 적용한다`() {
        mockMvc.get("/products") { param("categoryId", "10") }.andExpect {
            status { isOk() }
            jsonPath("$.data.items[*].id") { value(contains(5, 4, 1)) }
            jsonPath("$.data.totalElements") { value(3) }
        }
        mockMvc.get("/products") { param("keyword", "면") }.andExpect {
            status { isOk() }
            jsonPath("$.data.items[*].id") { value(contains(5, 4, 2)) }
        }
        mockMvc.get("/products") {
            param("categoryId", "10")
            param("keyword", "면")
            param("size", "1")
        }.andExpect {
            status { isOk() }
            jsonPath("$.data.items[*].id") { value(contains(5)) }
            jsonPath("$.data.totalElements") { value(2) }
            jsonPath("$.data.totalPages") { value(2) }
        }
    }

    @Test
    fun `퍼센트 밑줄 이스케이프 문자와 역슬래시는 문자 그대로 검색한다`() {
        insertProduct(6, 10, "역\\슬래시")
        listOf("%", "_", "!", "% 면_셔츠!").forEach { keyword ->
            mockMvc.get("/products") { param("keyword", keyword) }.andExpect {
                status { isOk() }
                jsonPath("$.data.items[*].id") { value(contains(4)) }
                jsonPath("$.data.totalElements") { value(1) }
            }
        }
        mockMvc.get("/products") { param("keyword", "\\") }.andExpect {
            status { isOk() }
            jsonPath("$.data.items[*].id") { value(contains(6)) }
        }
    }

    @Test
    fun `0부터 시작하는 페이지를 중복 없이 조회하고 범위 밖 페이지는 비어 있다`() {
        listOf(listOf(5, 4), listOf(2, 1), emptyList()).forEachIndexed { page, ids ->
            mockMvc.get("/products") {
                param("page", page.toString())
                param("size", "2")
            }.andExpect {
                status { isOk() }
                jsonPath("$.data.items[*].id") {
                    if (ids.isEmpty()) isEmpty() else value(contains(*ids.toTypedArray()))
                }
                jsonPath("$.data.page") { value(page) }
                jsonPath("$.data.size") { value(2) }
                jsonPath("$.data.totalElements") { value(4) }
                jsonPath("$.data.totalPages") { value(2) }
            }
        }
    }

    @Test
    fun `기본 크기는 20이고 최대 크기는 100이다`() {
        (6L..26L).forEach { insertProduct(it, 10, "추가 상품 $it") }
        mockMvc.get("/products").andExpect {
            status { isOk() }
            jsonPath("$.data.items.length()") { value(20) }
            jsonPath("$.data.items[0].id") { value(26) }
            jsonPath("$.data.totalElements") { value(25) }
            jsonPath("$.data.totalPages") { value(2) }
        }
        mockMvc.get("/products") { param("size", "100") }.andExpect {
            status { isOk() }
            jsonPath("$.data.items.length()") { value(25) }
            jsonPath("$.data.size") { value(100) }
        }
    }

    @Test
    fun `옵션이 없는 상품은 목록과 전체 개수에서 함께 제외된다`() {
        insertProduct(6, 10, "옵션 없는 셔츠", prices = emptyList())
        mockMvc.get("/products") { param("size", "2") }.andExpect {
            status { isOk() }
            jsonPath("$.data.items[*].id") { value(contains(5, 4)) }
            jsonPath("$.data.totalElements") { value(4) }
            jsonPath("$.data.totalPages") { value(2) }
        }
    }

    @Test
    fun `검색 결과가 없으면 빈 페이지를 반환한다`() {
        mockMvc.get("/products") { param("keyword", "없는 상품") }.andExpect {
            status { isOk() }
            jsonPath("$.data.items") { isEmpty() }
            jsonPath("$.data.totalElements") { value(0) }
            jsonPath("$.data.totalPages") { value(0) }
        }
        mockMvc.get("/products") { param("categoryId", "999") }.andExpect {
            status { isOk() }
            jsonPath("$.data.items") { isEmpty() }
        }
    }

    @Test
    fun `잘못된 페이지와 크기는 공통 400 응답을 반환한다`() {
        listOf(
            "page" to "-1",
            "page" to "abc",
            "page" to "1.5",
            "page" to "2147483648",
            "page" to "2147483647",
            "size" to "0",
            "size" to "-1",
            "size" to "101",
            "size" to "abc",
            "size" to "1.5",
            "size" to "2147483648",
        ).forEach { (name, value) ->
            mockMvc.get("/products") { param(name, value) }.andExpect {
                status { isBadRequest() }
                jsonPath("$.code") { value("INVALID_INPUT") }
                jsonPath("$.status") { value(400) }
                jsonPath("$.message") { isNotEmpty() }
            }
        }
    }

    @Test
    fun `판매 중 상품 상세는 설명과 모든 옵션을 반환한다`() {
        mockMvc.get("/products/1").andExpect {
            status { isOk() }
            jsonPath("$.code") { value("200.1") }
            jsonPath("$.data.id") { value(1) }
            jsonPath("$.data.categoryId") { value(10) }
            jsonPath("$.data.name") { value("기본 셔츠") }
            jsonPath("$.data.description") { value("기본 셔츠 설명") }
            jsonPath("$.data.options[*].id") { value(contains(10, 11)) }
            jsonPath("$.data.options[*].name") { value(contains("옵션 0", "옵션 1")) }
            jsonPath("$.data.options[*].price") { value(contains(15000, 9000)) }
        }
    }

    @Test
    fun `숨겨진 상품과 없는 상품은 공통 404 응답을 반환한다`() {
        listOf(3, 999).forEach { id ->
            mockMvc.get("/products/$id").andExpect {
                status { isNotFound() }
                jsonPath("$.code") { value("PRODUCT_NOT_FOUND") }
                jsonPath("$.status") { value(404) }
                jsonPath("$.message") { value("상품을 찾을 수 없습니다") }
            }
        }
    }

    private fun insertProduct(
        id: Long,
        categoryId: Long,
        name: String,
        status: String = "ON_SALE",
        prices: List<Long> = listOf(10000),
    ) {
        jdbc.update(
            "INSERT INTO products (id, category_id, name, description, status) VALUES (?, ?, ?, ?, ?)",
            id, categoryId, name, "$name 설명", status,
        )
        prices.forEachIndexed { index, price ->
            jdbc.update(
                "INSERT INTO product_options (id, product_id, name, price) VALUES (?, ?, ?, ?)",
                id * 10 + index, id, "옵션 $index", price,
            )
        }
    }

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val mysql = MySQLContainer("mysql:8.4.13")
    }
}
