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
import org.springframework.test.web.servlet.MockMvcResultMatchersDsl
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer

@SpringBootTest(properties = ["spring.jpa.hibernate.ddl-auto=validate"])
@AutoConfigureMockMvc
@Testcontainers
class ProductReadIntegrationTest(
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
            VALUES (1, NULL, '의류', 0), (10, 1, '상의', 0), (100, 10, '셔츠', 0), (20, NULL, '여성', 1), (30, NULL, '빈 카테고리', 2)
            """,
        )
        insertProduct(1, 100, "기본 셔츠")
        insertSku(11, 1, 15000)
        insertSku(12, 1, 9000)
        insertProduct(2, 20, "면 셔츠")
        insertSku(21, 2, 12000)
        insertProduct(3, 100, "숨겨진 셔츠", "HIDDEN")
        insertSku(31, 3, 1000)
        insertProduct(4, 10, "100% 면_셔츠!")
        insertSku(41, 4, 30000)
        insertSku(42, 4, 20000)
        insertProduct(5, 100, "100X 면A셔츠")
        insertSku(51, 5, 12000)
    }

    @Test
    fun `인증 없이 상품명으로 판매 중 상품을 최신순으로 검색한다`() {
        jdbcTemplate.update("UPDATE products SET image_url = 'https://img.example.com/product.webp' WHERE id = 1")
        search("셔츠").andExpect {
            status { isOk() }
            jsonPath("$.code") { value("200.1") }
            jsonPath("$.message") { value("ok") }
            jsonPath("$.data.items[*].id") { value(contains(5, 4, 2, 1)) }
            jsonPath("$.data.items[*].price") { value(contains(12000, 20000, 12000, 9000)) }
            jsonPath("$.data.items[*].soldOut") { value(contains(false, false, false, false)) }
            jsonPath("$.data.items[3].categoryId") { value(100) }
            jsonPath("$.data.items[3].brandId") { value(1) }
            jsonPath("$.data.items[3].brandName") { value("브랜드") }
            jsonPath("$.data.items[3].name") { value("기본 셔츠") }
            jsonPath("$.data.items[*].imageUrl") { value(contains(null, null, null, "https://img.example.com/product.webp")) }
            jsonPath("$.data.page") { value(0) }
            jsonPath("$.data.size") { value(20) }
            jsonPath("$.data.totalElements") { value(4) }
            jsonPath("$.data.totalPages") { value(1) }
        }
        search("  면 셔츠 ", "categoryId" to "100").andExpect {
            status { isOk() }
            jsonPath("$.data.items[*].id") { value(contains(2)) }
        }
        search("없는 상품").andExpect {
            status { isOk() }
            jsonPath("$.data.items") { isEmpty() }
            jsonPath("$.data.totalElements") { value(0) }
            jsonPath("$.data.totalPages") { value(0) }
        }
    }

    @Test
    fun `퍼센트 밑줄 이스케이프 문자와 역슬래시는 문자 그대로 검색한다`() {
        insertProduct(6, 10, "역\\슬래시")
        insertSku(61, 6, 10000)
        listOf("%", "_", "!", "% 면_셔츠!").forEach { keyword ->
            search(keyword).andExpect {
                status { isOk() }
                jsonPath("$.data.items[*].id") { value(contains(4)) }
                jsonPath("$.data.totalElements") { value(1) }
            }
        }
        search("\\").andExpect {
            status { isOk() }
            jsonPath("$.data.items[*].id") { value(contains(6)) }
        }
    }

    @Test
    fun `검색어가 없거나 공백뿐이거나 255자를 넘으면 공통 400 응답을 반환한다`() {
        mockMvc.get("/products/search").andExpect { invalidInput() }
        listOf("", "   ", "가".repeat(256)).forEach { search(it).andExpect { invalidInput() } }
        listOf("가".repeat(255), "😀".repeat(255), " ${"가".repeat(255)} ").forEach {
            search(it).andExpect { status { isOk() } }
        }
    }

    @Test
    fun `카테고리 상품은 모든 하위 카테고리의 상품을 포함한다`() {
        mapOf(1 to listOf(5, 4, 1), 10 to listOf(5, 4, 1), 100 to listOf(5, 1), 20 to listOf(2)).forEach { (categoryId, ids) ->
            mockMvc.get("/categories/$categoryId/products") { param("keyword", "무시") }.andExpect {
                status { isOk() }
                jsonPath("$.data.items[*].id") { value(contains(*ids.toTypedArray())) }
                jsonPath("$.data.totalElements") { value(ids.size) }
            }
        }
    }

    @Test
    fun `상품이 없는 카테고리는 빈 목록을, 없는 카테고리는 공통 404 응답을 반환한다`() {
        mockMvc.get("/categories/30/products").andExpect {
            status { isOk() }
            jsonPath("$.data.items") { isEmpty() }
            jsonPath("$.data.totalElements") { value(0) }
        }
        mockMvc.get("/categories/999/products").andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("CATEGORY_NOT_FOUND") }
            jsonPath("$.status") { value(404) }
            jsonPath("$.message") { value("카테고리를 찾을 수 없습니다") }
        }
    }

    @Test
    fun `브랜드 상품은 그 브랜드의 판매 중 상품만 정렬과 페이지를 적용해 조회한다`() {
        jdbcTemplate.update("INSERT INTO brands (id, name, description) VALUES (2, '다른 브랜드', '설명')")
        insertProduct(6, 100, "다른 브랜드 셔츠", brandId = 2)
        insertSku(61, 6, 10000)
        val expected = mapOf("LATEST" to listOf(5, 4, 2, 1), "PRICE_ASC" to listOf(1, 5, 2, 4), "PRICE_DESC" to listOf(4, 5, 2, 1))
        expected.forEach { (sort, ids) ->
            mockMvc.get("/brands/1/products") { param("sort", sort) }.andExpect {
                status { isOk() }
                jsonPath("$.data.items[*].id") { value(contains(*ids.toTypedArray())) }
                jsonPath("$.data.totalElements") { value(4) }
            }
        }
        mockMvc.get("/brands/1/products") {
            param("page", "1")
            param("size", "3")
        }.andExpect {
            status { isOk() }
            jsonPath("$.data.items[*].id") { value(contains(1)) }
            jsonPath("$.data.items[0].categoryId") { value(100) }
            jsonPath("$.data.items[0].name") { value("기본 셔츠") }
            jsonPath("$.data.items[0].price") { value(9000) }
            jsonPath("$.data.items[0].soldOut") { value(false) }
            jsonPath("$.data.page") { value(1) }
            jsonPath("$.data.size") { value(3) }
            jsonPath("$.data.totalElements") { value(4) }
            jsonPath("$.data.totalPages") { value(2) }
        }
        mockMvc.get("/brands/2/products").andExpect {
            status { isOk() }
            jsonPath("$.data.items[*].id") { value(contains(6)) }
            jsonPath("$.data.items[0].brandId") { value(2) }
            jsonPath("$.data.items[0].brandName") { value("다른 브랜드") }
        }
        mockMvc.get("/categories/100/products").andExpect {
            status { isOk() }
            jsonPath("$.data.items[*].id") { value(contains(6, 5, 1)) }
            jsonPath("$.data.items[*].brandId") { value(contains(2, 1, 1)) }
            jsonPath("$.data.items[*].brandName") { value(contains("다른 브랜드", "브랜드", "브랜드")) }
        }
    }

    @Test
    fun `상품이 없는 브랜드는 빈 목록을, 없는 브랜드는 공통 404 응답을 반환한다`() {
        jdbcTemplate.update("INSERT INTO brands (id, name, description) VALUES (2, '빈 브랜드', '설명')")
        mockMvc.get("/brands/2/products").andExpect {
            status { isOk() }
            jsonPath("$.data.items") { isArray() }
            jsonPath("$.data.items") { isEmpty() }
            jsonPath("$.data.totalElements") { value(0) }
        }
        mockMvc.get("/brands/999/products").andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("BRAND_NOT_FOUND") }
            jsonPath("$.status") { value(404) }
            jsonPath("$.message") { value("브랜드를 찾을 수 없습니다") }
        }
    }

    @Test
    fun `응답 가격으로 정렬하고 가격이 같으면 최신순이다`() {
        val expected = mapOf("LATEST" to listOf(5, 4, 2, 1), "PRICE_ASC" to listOf(1, 5, 2, 4), "PRICE_DESC" to listOf(4, 5, 2, 1))
        expected.forEach { (sort, ids) ->
            search("셔츠", "sort" to sort).andExpect {
                status { isOk() }
                jsonPath("$.data.items[*].id") { value(contains(*ids.toTypedArray())) }
            }
        }
        mockMvc.get("/categories/1/products") { param("sort", "PRICE_ASC") }.andExpect {
            status { isOk() }
            jsonPath("$.data.items[*].id") { value(contains(1, 5, 4)) }
        }
    }

    @Test
    fun `가격은 재고가 있는 판매 중 SKU의 최저가이고 모두 품절이면 판매 중 SKU의 최저가이다`() {
        insertProduct(6, 20, "일부 품절 바지")
        insertSku(61, 6, 5000, stock = 0)
        insertSku(62, 6, 8000)
        insertSku(63, 6, 1000, status = "STOPPED")
        insertProduct(7, 20, "모두 품절 바지")
        insertSku(71, 7, 7000, stock = 0)
        insertSku(72, 7, 6000, stock = 0)
        insertSku(73, 7, 1000, status = "STOPPED")
        search("바지", "sort" to "PRICE_ASC").andExpect {
            status { isOk() }
            jsonPath("$.data.items[*].id") { value(contains(7, 6)) }
            jsonPath("$.data.items[*].price") { value(contains(6000, 8000)) }
            jsonPath("$.data.items[*].soldOut") { value(contains(true, false)) }
        }
    }

    @Test
    fun `판매 중 SKU가 없는 상품은 목록과 전체 개수에서 제외되고 상세는 404이다`() {
        insertProduct(6, 100, "SKU 없는 셔츠")
        insertProduct(7, 100, "판매 중지 셔츠")
        insertSku(71, 7, 10000, status = "STOPPED")
        search("셔츠", "size" to "2").andExpect {
            status { isOk() }
            jsonPath("$.data.items[*].id") { value(contains(5, 4)) }
            jsonPath("$.data.totalElements") { value(4) }
            jsonPath("$.data.totalPages") { value(2) }
        }
        listOf(6, 7).forEach { assertProductNotFound(it) }
    }

    @Test
    fun `0부터 시작하는 페이지를 중복 없이 조회하고 범위 밖 페이지는 비어 있다`() {
        listOf(listOf(5, 4), listOf(2, 1), emptyList()).forEachIndexed { page, ids ->
            search("셔츠", "page" to page.toString(), "size" to "2").andExpect {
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
        (6L..26L).forEach {
            insertProduct(it, 100, "추가 셔츠 $it")
            insertSku(it * 10, it, 10000)
        }
        search("셔츠").andExpect {
            status { isOk() }
            jsonPath("$.data.items.length()") { value(20) }
            jsonPath("$.data.items[0].id") { value(26) }
            jsonPath("$.data.totalElements") { value(25) }
            jsonPath("$.data.totalPages") { value(2) }
        }
        search("셔츠", "size" to "100").andExpect {
            status { isOk() }
            jsonPath("$.data.items.length()") { value(25) }
            jsonPath("$.data.size") { value(100) }
        }
    }

    @Test
    fun `잘못된 페이지, 크기, 정렬은 공통 400 응답을 반환한다`() {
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
            "sort" to "POPULAR",
            "sort" to "latest",
        ).forEach { (name, value) ->
            search("셔츠", name to value).andExpect { invalidInput() }
            mockMvc.get("/categories/1/products") { param(name, value) }.andExpect { invalidInput() }
            mockMvc.get("/brands/1/products") { param(name, value) }.andExpect { invalidInput() }
        }
    }

    @Test
    fun `숫자가 아닌 경로 변수는 공통 400 응답을 반환한다`() {
        listOf("/products/abc", "/products/1.5", "/categories/abc/products", "/brands/abc/products").forEach { path ->
            mockMvc.get(path).andExpect { invalidInput() }
        }
    }

    @Test
    fun `기존 상품 목록 경로는 제거되었다`() {
        mockMvc.get("/products").andExpect { status { isNotFound() } }
    }

    @Test
    fun `상품 상세는 판매 중 SKU와 그 SKU가 쓰는 옵션값만 순서대로 반환한다`() {
        insertProduct(6, 20, "틴트")
        jdbcTemplate.update("UPDATE products SET image_url = 'https://img.example.com/tint.webp' WHERE id = 6")
        jdbcTemplate.update("INSERT INTO product_option_groups (id, product_id, name) VALUES (1, 6, '호수'), (2, 6, '용량')")
        jdbcTemplate.update(
            """
            INSERT INTO product_option_values (id, option_group_id, name, image_url, color_code, sort_order)
            VALUES (1, 2, '10ml', NULL, NULL, 0),
                   (11, 1, '01호', 'https://img.example.com/1.png', '#D9476A', 2), (12, 1, '02호', NULL, NULL, 1),
                   (13, 1, '03호', NULL, NULL, 1), (14, 1, '중지', NULL, NULL, 0), (15, 1, '미사용', NULL, NULL, 0)
            """,
        )
        insertSku(61, 6, 15000, optionValues = mapOf(1 to 11, 2 to 1))
        insertSku(62, 6, 16000, stock = 0, optionValues = mapOf(1 to 12, 2 to 1))
        insertSku(63, 6, 17000, optionValues = mapOf(1 to 13, 2 to 1))
        insertSku(64, 6, 18000, status = "STOPPED", optionValues = mapOf(1 to 14, 2 to 1))
        mockMvc.get("/products/6").andExpect {
            status { isOk() }
            jsonPath("$.code") { value("200.1") }
            jsonPath("$.data.id") { value(6) }
            jsonPath("$.data.categoryId") { value(20) }
            jsonPath("$.data.brandId") { value(1) }
            jsonPath("$.data.brandName") { value("브랜드") }
            jsonPath("$.data.name") { value("틴트") }
            jsonPath("$.data.description") { value("틴트 설명") }
            jsonPath("$.data.imageUrl") { value("https://img.example.com/tint.webp") }
            jsonPath("$.data.options") { doesNotExist() }
            jsonPath("$.data.optionGroups[*].id") { value(contains(1, 2)) }
            jsonPath("$.data.optionGroups[*].name") { value(contains("호수", "용량")) }
            jsonPath("$.data.optionGroups[0].values[*].id") { value(contains(12, 13, 11)) }
            jsonPath("$.data.optionGroups[0].values[*].name") { value(contains("02호", "03호", "01호")) }
            jsonPath("$.data.optionGroups[0].values[*].imageUrl") { value(contains(null, null, "https://img.example.com/1.png")) }
            jsonPath("$.data.optionGroups[0].values[*].colorCode") { value(contains(null, null, "#D9476A")) }
            jsonPath("$.data.optionGroups[1].values[*].id") { value(contains(1)) }
            jsonPath("$.data.skus[*].id") { value(contains(61, 62, 63)) }
            jsonPath("$.data.skus[*].price") { value(contains(15000, 16000, 17000)) }
            jsonPath("$.data.skus[*].soldOut") { value(contains(false, true, false)) }
            jsonPath("$.data.skus[0].optionValueIds") { value(contains(11, 1)) }
            jsonPath("$.data.skus[0].skuCode") { doesNotExist() }
            jsonPath("$.data.skus[0].stock") { doesNotExist() }
        }
    }

    @Test
    fun `옵션이 없는 상품 상세는 옵션 종류가 비어 있고 SKU가 1개이다`() {
        mockMvc.get("/products/2").andExpect {
            status { isOk() }
            jsonPath("$.data.optionGroups") { isArray() }
            jsonPath("$.data.optionGroups") { isEmpty() }
            jsonPath("$.data.skus.length()") { value(1) }
            jsonPath("$.data.skus[0].optionValueIds") { isArray() }
            jsonPath("$.data.skus[0].optionValueIds") { isEmpty() }
        }
    }

    @Test
    fun `숨겨진 상품과 없는 상품은 공통 404 응답을 반환한다`() {
        listOf(3, 999).forEach { assertProductNotFound(it) }
    }

    private fun search(keyword: String, vararg params: Pair<String, String>): ResultActionsDsl =
        mockMvc.get("/products/search") {
            param("keyword", keyword)
            params.forEach { (name, value) -> param(name, value) }
        }

    private fun MockMvcResultMatchersDsl.invalidInput() {
        status { isBadRequest() }
        jsonPath("$.code") { value("INVALID_INPUT") }
        jsonPath("$.status") { value(400) }
        jsonPath("$.message") { isNotEmpty() }
    }

    private fun assertProductNotFound(id: Int) {
        mockMvc.get("/products/$id").andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("PRODUCT_NOT_FOUND") }
            jsonPath("$.status") { value(404) }
            jsonPath("$.message") { value("상품을 찾을 수 없습니다") }
        }
    }

    private fun insertProduct(id: Long, categoryId: Long, name: String, status: String = "ON_SALE", brandId: Long = 1) = jdbcTemplate.update(
        "INSERT INTO products (id, category_id, brand_id, name, description, status) VALUES (?, ?, ?, ?, ?, ?)",
        id, categoryId, brandId, name, "$name 설명", status,
    )

    private fun insertSku(
        id: Long,
        productId: Long,
        price: Long,
        status: String = "ON_SALE",
        stock: Int = 10,
        optionValues: Map<Int, Int> = emptyMap(),
    ) {
        jdbcTemplate.update(
            "INSERT INTO product_skus (id, product_id, sku_code, price, status, stock, option_key) VALUES (?, ?, ?, ?, ?, ?, ?)",
            id, productId, "SKU-$id", price, status, stock, if (optionValues.isEmpty()) "$id" else optionValues.values.sorted().joinToString("-"),
        )
        optionValues.forEach { (groupId, valueId) ->
            jdbcTemplate.update("INSERT INTO product_sku_option_values (sku_id, option_group_id, option_value_id) VALUES (?, ?, ?)", id, groupId, valueId)
        }
    }

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val mysql = MySQLContainer("mysql:8.4.13")
    }
}
