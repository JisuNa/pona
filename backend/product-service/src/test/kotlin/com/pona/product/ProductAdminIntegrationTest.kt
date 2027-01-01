package com.pona.product

import com.jayway.jsonpath.JsonPath
import com.pona.product.application.port.out.InventoryClient
import java.sql.DriverManager
import java.util.concurrent.CompletableFuture
import org.hamcrest.Matchers.contains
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
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.request
import org.springframework.transaction.support.TransactionTemplate
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer

@SpringBootTest(properties = ["spring.jpa.hibernate.ddl-auto=validate"])
@AutoConfigureMockMvc
@Testcontainers
@MockitoBean(types = [InventoryClient::class])
class ProductAdminIntegrationTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val jdbcTemplate: JdbcTemplate,
    @Autowired private val transactionTemplate: TransactionTemplate,
) {
    @BeforeEach
    fun setUp() {
        listOf(
            "product_sku_option_value", "product_sku", "product_option_value", "product_option_group", "product",
        ).forEach { jdbcTemplate.update("DELETE FROM $it") }
        jdbcTemplate.update("DELETE FROM category ORDER BY id DESC")
        jdbcTemplate.update("DELETE FROM brand")
        jdbcTemplate.update("INSERT INTO brand (id, name, description) VALUES (1, '브랜드', '설명'), (2, '다른 브랜드', '설명')")
        jdbcTemplate.update(
            """
            INSERT INTO category (id, parent_id, name, sort_order)
            VALUES (1, NULL, '메이크업', 0), (10, 1, '베이스', 0), (100, 10, '쿠션', 0), (20, NULL, '향수', 1)
            """,
        )
    }

    @Test
    fun `옵션과 SKU를 포함한 상품을 한 번에 등록하고 수정 화면용으로 조회한다`() {
        val id = create().id()
        detail(id).andExpect {
            status { isOk() }
            jsonPath("$.code") { value("200.1") }
            jsonPath("$.data.id") { value(id) }
            jsonPath("$.data.categoryId") { value(100) }
            jsonPath("$.data.brandId") { value(1) }
            jsonPath("$.data.name") { value("커버 쿠션") }
            jsonPath("$.data.description") { value("설명") }
            jsonPath("$.data.imageUrl") { value("https://img.example.com/cushion.webp") }
            jsonPath("$.data.status") { value("HIDDEN") }
            jsonPath("$.data.optionGroups[*].name") { value(contains("용량", "색상")) }
            jsonPath("$.data.optionGroups[0].values[*].name") { value(contains("50ml", "10ml")) }
            jsonPath("$.data.optionGroups[1].values[*].name") { value(contains("02호", "01호")) }
            jsonPath("$.data.optionGroups[1].values[*].imageUrl") { value(contains("https://img.example.com/2.png", null)) }
            jsonPath("$.data.optionGroups[1].values[*].colorCode") { value(contains(null, "#F1d3B8")) }
            jsonPath("$.data.skus[*].skuCode") { value(contains("CUSHION-A", "CUSHION-B")) }
            jsonPath("$.data.skus[*].price") { value(contains(18000, 9000)) }
            jsonPath("$.data.skus[*].status") { value(contains("ON_SALE", "STOPPED")) }
            jsonPath("$.data.skus[*].stock") { value(contains(100, 0)) }
        }
        val groups = optionGroups(id)
        val skuValueIds = JsonPath.parse(detail(id).andReturn().response.contentAsString).read<List<List<Int>>>("$.data.skus[*].optionValueIds")
        assertEquals(listOf(listOf(groups[0].second[0], groups[1].second[1]), listOf(groups[0].second[1], groups[1].second[0])), skuValueIds.map { ids -> ids.map { it.toLong() } })
        assertEquals(
            skuValueIds.map { it.sorted().joinToString("-") },
            jdbcTemplate.queryForList("SELECT option_key FROM product_sku ORDER BY id", String::class.java),
        )
    }

    @Test
    fun `옵션이 없는 상품은 기본 SKU 하나로 등록한다`() {
        val id = simpleProduct("BASIC")
        detail(id).andExpect {
            jsonPath("$.data.optionGroups") { isEmpty() }
            jsonPath("$.data.skus.length()") { value(1) }
            jsonPath("$.data.skus[0].optionValueIds") { isEmpty() }
        }
        assertEquals("", jdbcTemplate.queryForObject("SELECT option_key FROM product_sku", String::class.java))
    }

    @Test
    fun `상품 등록 입력값이 올바르지 않으면 400이고 아무것도 저장하지 않는다`() {
        val sixGroups = (1..6).joinToString(prefix = "[", postfix = "]") { """{"name": "종류$it", "values": [{"name": "값"}]}""" }
        val replacements = listOf(
            "\"categoryId\": 100," to "",
            "\"brandId\": 1," to "",
            "\"커버 쿠션\"" to "\" \"",
            "\"커버 쿠션\"" to "\"${"가".repeat(256)}\"",
            "\"설명\"" to "null",
            "\"설명\"" to "\"${"가".repeat(21846)}\"",
            "\"HIDDEN\"" to "\"STOPPED\"",
            "\"HIDDEN\"" to "1",
            "\"용량\"" to "\"${"가".repeat(51)}\"",
            "\"50ml\"}, {" to "\"50ml\"}, null, {",
            "https://img" to "http://img",
            "https://img.example.com/2.png" to "https://",
            "https://img.example.com/cushion.webp" to "http://img.example.com/cushion.webp",
            "https://img.example.com/2.png" to "https://img.example.com/${"a".repeat(2048)}",
            "#F1d3B8" to "#F1d3B",
            "#F1d3B8" to "F1d3B80",
            "\"cushion-a\"" to "\"\"",
            "\"cushion-a\"" to "1",
            "\"용량\"" to "\" \"",
            "\"cushion-a\"" to "\"${"ß".repeat(26)}\"",
            "18000" to "0",
            "18000" to "1.5",
            "\"stock\": 100" to "\"stock\": -1",
            "\"stock\": 100" to "\"stock\": 2147483648",
            "\"stock\": 100," to "",
            "\"ON_SALE\"" to "\"HIDDEN\"",
            "[\"50ml\", \"01호\"]" to "[\"01호\", \"50ml\"]",
            "[\"50ml\", \"01호\"]" to "[\"50ml\"]",
            "[\"50ml\", \"01호\"]" to "[\"50ml\", null]",
            "[\"50ml\", \"01호\"]" to "[\"10ml\", \"02호\"]",
        )
        replacements.forEach { (from, to) ->
            assertEquals(true, from in PRODUCT, from)
            create(PRODUCT.replaceFirst(from, to)).expectInvalid()
        }
        val sku = """{"skuCode": "A", "price": 1, "stock": 0, "status": "ON_SALE", "optionValues": []}"""
        listOf(
            product("[]", "[]"),
            product("[]", "[$sku, ${sku.replace("\"A\"", "\"B\"")}]"),
            product("""[{"name": "색상", "values": []}]""", "[$sku]"),
            product(sixGroups, "[${sku.replace("[]", """["값", "값", "값", "값", "값", "값"]""")}]"),
            product("null", "[$sku]"),
            product("[]", "[null]"),
        ).forEach { create(it).expectInvalid() }
        assertEquals(0, count("product"))
    }

    @Test
    fun `상품 등록에서 옵션 이름이 겹치면 409이고 아무것도 저장하지 않는다`() {
        listOf(
            "\"용량\"" to "\"색상\"",
            "\"10ml\"}" to "\"10ml\"}, {\"name\": \"50ML\"}",
            "\"10ml\"}" to "\"10ml\"}, {\"name\": \"５０ｍｌ\"}",
            "\"10ml\"}" to "\"10ml\"}, {\"name\": \" 50ml \"}",
        ).forEach { (from, to) ->
            create(PRODUCT.replaceFirst(from, to)).expectError(409, "OPTION_NAME_CONFLICT")
        }
        assertEquals(0, count("product"))
    }

    @Test
    fun `이름과 SKU 코드는 앞뒤 공백을 없앤 뒤 검사하고 저장한다`() {
        val name = "가".repeat(255)
        val id = create(
            PRODUCT.replace("커버 쿠션", " $name ")
                .replace("\"용량\"", "\" 용량 \"")
                .replaceFirst("\"50ml\"", "\" 50ml \"")
                .replace("\"01호\"]", "\" 01호 \"]")
                .replace("cushion-a", " cushion-a "),
        ).id()
        detail(id).andExpect {
            jsonPath("$.data.name") { value(name) }
            jsonPath("$.data.optionGroups[*].name") { value(contains("용량", "색상")) }
            jsonPath("$.data.optionGroups[0].values[*].name") { value(contains("50ml", "10ml")) }
            jsonPath("$.data.skus[*].skuCode") { value(contains("CUSHION-A", "CUSHION-B")) }
        }
        send(HttpMethod.PATCH, "/admin/products/$id", """{"categoryId": 100, "brandId": 1, "name": " 새 이름 ", "description": ""}""")
            .andExpect { status { isOk() } }
        detail(id).andExpect {
            jsonPath("$.data.name") { value("새 이름") }
            jsonPath("$.data.imageUrl") { value(null) }
        }
        val (size, color) = optionGroups(id)
        createSku(id, " cushion-b ", listOf(size.second[0], color.second[0])).expectError(409, "DUPLICATE_SKU_CODE")
    }

    @Test
    fun `상품 이름과 설명의 최대 길이까지 등록한다`() {
        create(PRODUCT.replace("커버 쿠션", "😀".repeat(255)).replace("\"설명\"", "\"${"가".repeat(21845)}\"")).id()
    }

    @Test
    fun `없거나 최하위가 아닌 카테고리에는 상품을 등록하거나 옮길 수 없다`() {
        val id = create().id()
        listOf(999 to (404 to "CATEGORY_NOT_FOUND"), 10 to (409 to "CATEGORY_NOT_LEAF")).forEach { (categoryId, error) ->
            create(PRODUCT.replace("\"categoryId\": 100", "\"categoryId\": $categoryId")).expectError(error.first, error.second)
            update(id, categoryId).expectError(error.first, error.second)
        }
    }

    @Test
    fun `없는 브랜드로 상품을 등록하거나 옮길 수 없다`() {
        val id = create().id()
        create(PRODUCT.replace("\"brandId\": 1", "\"brandId\": 999")).expectError(404, "BRAND_NOT_FOUND")
        update(id, 100, 999).expectError(404, "BRAND_NOT_FOUND")
        assertEquals(1, count("product"))
    }

    @Test
    fun `저장 중 다른 요청이 카테고리를 삭제하면 404이다`() {
        val response = transactionTemplate.execute {
            jdbcTemplate.update("DELETE FROM category WHERE id = 20")
            val future = CompletableFuture.supplyAsync { create(PRODUCT.replace("\"categoryId\": 100", "\"categoryId\": 20")) }
            awaitLockWait()
            future
        }
        checkNotNull(response).get().expectError(404, "CATEGORY_NOT_FOUND")
    }

    @Test
    fun `SKU 코드가 겹치면 409이고 상품 전체를 롤백한다`() {
        simpleProduct("CUSHION-B")
        create().expectError(409, "DUPLICATE_SKU_CODE")
        create(PRODUCT.replace("cushion-b", "Cushion-A")).expectError(409, "DUPLICATE_SKU_CODE")
        assertEquals(1, count("product"))
        assertEquals(1, count("product_sku"))
        assertEquals(0, count("product_option_group"))
        assertEquals(0, count("product_option_value"))
        assertEquals(0, count("product_sku_option_value"))
    }

    @Test
    fun `기본 정보와 판매 상태는 해당 컬럼만 바꾼다`() {
        val id = create().id()
        update(id, 20).andExpect {
            status { isOk() }
            jsonPath("$.data.id") { value(id) }
        }
        send(HttpMethod.PUT, "/admin/products/$id/status", """{"status": "ON_SALE"}""").andExpect {
            status { isOk() }
            jsonPath("$.data.id") { value(id) }
        }
        detail(id).andExpect {
            jsonPath("$.data.categoryId") { value(20) }
            jsonPath("$.data.brandId") { value(2) }
            jsonPath("$.data.name") { value("새 이름") }
            jsonPath("$.data.description") { value("") }
            jsonPath("$.data.imageUrl") { value("https://img.example.com/new.webp") }
            jsonPath("$.data.status") { value("ON_SALE") }
            jsonPath("$.data.skus.length()") { value(2) }
        }
        mockMvc.get("/products/$id").andExpect {
            status { isOk() }
            jsonPath("$.data.skus.length()") { value(1) }
        }
        send(HttpMethod.PUT, "/admin/products/$id/status", """{"status": "ON_SALE"}""").andExpect { status { isOk() } }
    }

    @Test
    fun `기본 정보와 판매 상태 입력값이 올바르지 않으면 400이다`() {
        val id = create().id()
        listOf("{}", """{"categoryId": 100, "brandId": 1, "name": "이름"}""", """{"categoryId": 100, "brandId": 1, "name": "", "description": ""}""", """{"categoryId": 100, "brandId": 1, "name": "이름", "description": "", "imageUrl": "http://img.example.com/1.webp"}""").forEach {
            send(HttpMethod.PATCH, "/admin/products/$id", it).expectInvalid()
        }
        listOf("{}", """{"status": null}""", """{"status": ""}""", """{"status": "STOPPED"}""", """{"status": 0}""").forEach {
            send(HttpMethod.PUT, "/admin/products/$id/status", it).expectInvalid()
        }
    }

    @Test
    fun `없는 상품은 404이다`() {
        detail(999).expectError(404, "PRODUCT_NOT_FOUND")
        update(999, 100).expectError(404, "PRODUCT_NOT_FOUND")
        send(HttpMethod.PUT, "/admin/products/999/status", """{"status": "HIDDEN"}""").expectError(404, "PRODUCT_NOT_FOUND")
        updateOptions(999, "[]").expectError(404, "PRODUCT_NOT_FOUND")
        createSku(999, "NEW", emptyList()).expectError(404, "PRODUCT_NOT_FOUND")
    }

    @Test
    fun `숨긴 상품까지 카테고리, 상태, 검색어로 최신순 조회한다`() {
        val cushion = create().id()
        val basic = simpleProduct("BASIC", categoryId = 20, status = "ON_SALE")
        val stopped = simpleProduct("STOP", skuStatus = "STOPPED")
        list().andExpect {
            status { isOk() }
            jsonPath("$.data.items[*].id") { value(contains(stopped.toInt(), basic.toInt(), cushion.toInt())) }
            jsonPath("$.data.items[*].price") { value(contains(null, 1000, 18000)) }
            jsonPath("$.data.items[*].stock") { value(contains(5, 5, 100)) }
            jsonPath("$.data.items[*].status") { value(contains("HIDDEN", "ON_SALE", "HIDDEN")) }
            jsonPath("$.data.items[2].categoryId") { value(100) }
            jsonPath("$.data.items[2].name") { value("커버 쿠션") }
            jsonPath("$.data.page") { value(0) }
            jsonPath("$.data.size") { value(20) }
            jsonPath("$.data.totalElements") { value(3) }
            jsonPath("$.data.totalPages") { value(1) }
        }
        listOf(
            arrayOf("categoryId" to "1") to listOf(stopped, cushion),
            arrayOf("categoryId" to "999") to emptyList(),
            arrayOf("status" to "ON_SALE") to listOf(basic),
            arrayOf("keyword" to " 쿠션 ") to listOf(cushion),
            arrayOf("keyword" to " ") to listOf(stopped, basic, cushion),
            arrayOf("keyword" to "%") to emptyList(),
            arrayOf("categoryId" to "100", "status" to "HIDDEN", "keyword" to "기본") to listOf(stopped),
            arrayOf("page" to "1", "size" to "2") to listOf(cushion),
        ).forEach { (params, ids) ->
            list(*params).andExpect {
                status { isOk() }
                jsonPath("$.data.items[*].id") {
                    if (ids.isEmpty()) isEmpty() else value(contains(*ids.map { it.toInt() }.toTypedArray()))
                }
                jsonPath("$.data.totalElements") { value(if (params[0].first == "page") 3 else ids.size) }
            }
        }
        listOf("status" to "STOPPED", "categoryId" to "abc", "page" to "-1", "size" to "101").forEach { list(it).expectInvalid() }
    }

    @Test
    fun `재고 합계는 int 범위를 넘어도 정확하다`() {
        create().id()
        jdbcTemplate.update("UPDATE product_sku SET stock = 2147483647")
        list().andExpect { jsonPath("$.data.items[0].stock") { value(4294967294L) } }
    }

    @Test
    fun `옵션 이름을 바꾸고 옵션값을 추가하고 배열 순서대로 정렬한다`() {
        val id = create().id()
        val (size, color) = optionGroups(id)
        val request = """
            [{"id": ${color.first}, "name": " 컬러 ", "values": [
                {"name": "03호", "imageUrl": "https://img.example.com/3.png", "colorCode": "#000000"},
                {"id": ${color.second[1]}, "name": " 01호 "},
                {"id": ${color.second[0]}, "name": "02호"}]},
             {"id": ${size.first}, "name": "용량", "values": [{"id": ${size.second[0]}, "name": "50ML"}, {"id": ${size.second[1]}, "name": "10ml"}]}]
        """
        updateOptions(id, request).andExpect {
            status { isOk() }
            jsonPath("$.data.optionGroups[*].id") { value(contains(size.first.toInt(), color.first.toInt())) }
            jsonPath("$.data.optionGroups[*].name") { value(contains("용량", "컬러")) }
            jsonPath("$.data.optionGroups[0].values[*].name") { value(contains("50ML", "10ml")) }
            jsonPath("$.data.optionGroups[1].values[*].name") { value(contains("03호", "01호", "02호")) }
            jsonPath("$.data.optionGroups[1].values[0].id") { isNumber() }
            jsonPath("$.data.optionGroups[1].values[*].imageUrl") { value(contains("https://img.example.com/3.png", null, null)) }
            jsonPath("$.data.optionGroups[1].values[*].colorCode") { value(contains("#000000", null, null)) }
        }
        val after = optionGroups(id)
        assertEquals(color.second.toSet(), after[1].second.drop(1).toSet())
        assertEquals(4, count("product_sku_option_value"))
        assertEquals(5, count("product_option_value"))
    }

    @Test
    fun `옵션이 없는 상품은 빈 옵션 목록만 받는다`() {
        val id = simpleProduct("BASIC")
        updateOptions(id, "[]").andExpect {
            status { isOk() }
            jsonPath("$.data.optionGroups") { isEmpty() }
        }
        updateOptions(id, """[{"id": 1, "name": "색상", "values": [{"name": "01호"}]}]""").expectInvalid()
    }

    @Test
    fun `옵션 식별자가 빠지거나 겹치거나 다른 옵션의 것이면 400, 이름이 충돌하면 409이다`() {
        val id = create().id()
        val (size, color) = optionGroups(id)
        val (s1, s2) = size.second
        val (c1, c2) = color.second
        fun group(id: Long, name: String, vararg values: Pair<Long?, String>) =
            """{"id": $id, "name": "$name", "values": [${values.joinToString { (valueId, valueName) -> """{"id": $valueId, "name": "$valueName"}""" }}]}"""
        val sizeGroup = group(size.first, "용량", s1 to "50ml", s2 to "10ml")
        val colorGroup = group(color.first, "색상", c1 to "02호", c2 to "01호")
        listOf(
            sizeGroup,
            "$sizeGroup, $sizeGroup",
            "$sizeGroup, $colorGroup, $colorGroup",
            "$sizeGroup, ${group(999, "색상", c1 to "02호", c2 to "01호")}",
            "$sizeGroup, ${group(color.first, "색상", c1 to "02호")}",
            "$sizeGroup, ${group(color.first, "색상")}",
            "$sizeGroup, ${group(color.first, "색상", c1 to "02호", c1 to "01호")}",
            "$sizeGroup, ${group(color.first, "색상", c1 to "02호", c2 to "01호", c2 to "03호")}",
            "$sizeGroup, ${group(color.first, "색상", c1 to "02호", s1 to "01호")}",
            "${group(size.first, "", s1 to "50ml", s2 to "10ml")}, $colorGroup",
            "$sizeGroup, null",
            "$sizeGroup, ${colorGroup.replace("\"id\": ${color.first}, ", "")}",
        ).forEach { updateOptions(id, "[$it]").expectInvalid() }
        updateOptions(id, "null").expectInvalid()
        listOf(
            "$sizeGroup, ${group(color.first, "용량", c1 to "02호", c2 to "01호")}",
            "$sizeGroup, ${group(color.first, "색상", c1 to "01호", c2 to "01호")}",
            "$sizeGroup, ${group(color.first, "색상", c1 to "01호", c2 to "02호")}",
            "$sizeGroup, ${group(color.first, "색상", c1 to "02호", c2 to "Café", null to "CAFE")}",
            "${group(size.first, "용량", s1 to "10ML", s2 to "20ml")}, $colorGroup",
            "${group(size.first, "색상", s1 to "50ml", s2 to "10ml")}, ${group(color.first, "용량", c1 to "02호", c2 to "01호")}",
        ).forEach { updateOptions(id, "[$it]").expectError(409, "OPTION_NAME_CONFLICT") }
        assertEquals(listOf(size, color), optionGroups(id))
        updateOptions(id, "[$sizeGroup, $colorGroup]").andExpect { status { isOk() } }
    }

    @Test
    fun `저장 중 다른 요청이 같은 옵션값 이름을 추가하면 모두 롤백하고 409이다`() {
        val id = create().id()
        val (size, color) = optionGroups(id)
        val request = """
            [{"id": ${size.first}, "name": "크기", "values": [{"id": ${size.second[0]}, "name": "50ml"}, {"id": ${size.second[1]}, "name": "10ml"}]},
             {"id": ${color.first}, "name": "색상", "values": [
                {"id": ${color.second[0]}, "name": "02호"}, {"id": ${color.second[1]}, "name": "01호"}, {"name": "03호"}]}]
        """
        val response = transactionTemplate.execute {
            jdbcTemplate.update("INSERT INTO product_option_value (option_group_id, name, sort_order) VALUES (?, '03호', 2)", color.first)
            val future = CompletableFuture.supplyAsync { updateOptions(id, request) }
            awaitLockWait()
            future
        }
        checkNotNull(response).get().expectError(409, "OPTION_NAME_CONFLICT")
        detail(id).andExpect { jsonPath("$.data.optionGroups[*].name") { value(contains("용량", "색상")) } }
    }

    @Test
    fun `새 옵션 조합의 SKU를 추가한다`() {
        val id = create().id()
        val (size, color) = optionGroups(id)
        val values = listOf(color.second[0], size.second[0])
        val skuId = createSku(id, "new-1", values).id()
        detail(id).andExpect {
            jsonPath("$.data.skus.length()") { value(3) }
            jsonPath("$.data.skus[2].id") { value(skuId) }
            jsonPath("$.data.skus[2].skuCode") { value("NEW-1") }
            jsonPath("$.data.skus[2].price") { value(500) }
            jsonPath("$.data.skus[2].stock") { value(3) }
            jsonPath("$.data.skus[2].status") { value("ON_SALE") }
            jsonPath("$.data.skus[2].optionValueIds") { value(contains(size.second[0].toInt(), color.second[0].toInt())) }
        }
        assertEquals(
            values.sorted().joinToString("-"),
            jdbcTemplate.queryForObject("SELECT option_key FROM product_sku WHERE id = ?", String::class.java, skuId),
        )
        createSku(id, "NEW-2", values.reversed()).expectError(409, "DUPLICATE_SKU_OPTIONS")
        createSku(id, "New-1", listOf(size.second[1], color.second[1])).expectError(409, "DUPLICATE_SKU_CODE")
        assertEquals(3, count("product_sku"))
        assertEquals(6, count("product_sku_option_value"))
    }

    @Test
    fun `나중에 추가한 옵션값을 쓰는 SKU도 옵션값 식별자 오름차순으로 조합을 저장한다`() {
        val id = create().id()
        val (size, color) = optionGroups(id)
        updateOptions(
            id,
            """
            [{"id": ${size.first}, "name": "용량", "values": [
                {"id": ${size.second[0]}, "name": "50ml"}, {"id": ${size.second[1]}, "name": "10ml"}, {"name": "30ml"}]},
             {"id": ${color.first}, "name": "색상", "values": [
                {"id": ${color.second[0]}, "name": "02호"}, {"id": ${color.second[1]}, "name": "01호"}]}]
            """,
        ).andExpect { status { isOk() } }
        val added = optionGroups(id)[0].second[2]
        val skuId = createSku(id, "NEW", listOf(added, color.second[0])).id()
        assertEquals(
            "${color.second[0]}-$added",
            jdbcTemplate.queryForObject("SELECT option_key FROM product_sku WHERE id = ?", String::class.java, skuId),
        )
    }

    @Test
    fun `저장 중 다른 요청이 같은 옵션 종류 이름을 저장하면 409이다`() {
        val id = create().id()
        val (size, color) = optionGroups(id)
        val request = """
            [{"id": ${size.first}, "name": "크기", "values": [{"id": ${size.second[0]}, "name": "50ml"}, {"id": ${size.second[1]}, "name": "10ml"}]},
             {"id": ${color.first}, "name": "색상", "values": [{"id": ${color.second[0]}, "name": "02호"}, {"id": ${color.second[1]}, "name": "01호"}]}]
        """
        val response = transactionTemplate.execute {
            jdbcTemplate.update("UPDATE product_option_group SET name = '크기' WHERE id = ?", color.first)
            val future = CompletableFuture.supplyAsync { updateOptions(id, request) }
            awaitLockWait()
            future
        }
        checkNotNull(response).get().expectError(409, "OPTION_NAME_CONFLICT")
    }

    @Test
    fun `SKU 추가 입력값이 올바르지 않으면 400이다`() {
        val id = create().id()
        val (size, color) = optionGroups(id)
        listOf(
            emptyList(),
            listOf(size.second[0]),
            listOf(size.second[0], size.second[1]),
            listOf(size.second[0], size.second[0]),
            listOf(size.second[0], color.second[0], color.second[0]),
            listOf(size.second[0], 999999),
            listOf(size.second[0], null),
        ).forEach { createSku(id, "NEW", it).expectInvalid() }
        val basic = simpleProduct("BASIC")
        createSku(basic, "NEW", listOf(size.second[0])).expectInvalid()
        createSku(basic, "NEW", emptyList()).expectError(409, "DUPLICATE_SKU_OPTIONS")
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

    private fun create(body: String = PRODUCT) = send(HttpMethod.POST, "/admin/products", body)

    private fun simpleProduct(
        skuCode: String,
        categoryId: Long = 100,
        status: String = "HIDDEN",
        skuStatus: String = "ON_SALE",
    ): Long = create(
        product(
            "[]",
            """[{"skuCode": "$skuCode", "price": 1000, "stock": 5, "status": "$skuStatus", "optionValues": []}]""",
            categoryId,
            status,
        ),
    ).id()

    private fun product(optionGroups: String, skus: String, categoryId: Long = 100, status: String = "HIDDEN") =
        """{"categoryId": $categoryId, "brandId": 1, "name": "기본 상품", "description": "", "status": "$status", "optionGroups": $optionGroups, "skus": $skus}"""

    private fun detail(id: Long) = send(HttpMethod.GET, "/admin/products/$id")

    private fun list(vararg params: Pair<String, String>) = mockMvc.get("/admin/products") {
        params.forEach { (name, value) -> param(name, value) }
    }

    private fun update(id: Long, categoryId: Int, brandId: Int = 2) = send(
        HttpMethod.PATCH,
        "/admin/products/$id",
        """{"categoryId": $categoryId, "brandId": $brandId, "name": "새 이름", "description": "", "imageUrl": "https://img.example.com/new.webp"}""",
    )

    private fun updateOptions(id: Long, optionGroups: String) =
        send(HttpMethod.PUT, "/admin/products/$id/option-groups", """{"optionGroups": $optionGroups}""")

    private fun createSku(productId: Long, skuCode: String, optionValueIds: List<Long?>) = send(
        HttpMethod.POST,
        "/admin/products/$productId/skus",
        """{"skuCode": "$skuCode", "price": 500, "stock": 3, "status": "ON_SALE", "optionValueIds": $optionValueIds}""",
    )

    private fun optionGroups(productId: Long): List<Pair<Long, List<Long>>> = jdbcTemplate.queryForList(
        "SELECT id FROM product_option_group WHERE product_id = ? ORDER BY id", Long::class.java, productId,
    ).filterNotNull().map { groupId ->
        groupId to jdbcTemplate.queryForList(
            "SELECT id FROM product_option_value WHERE option_group_id = ? ORDER BY sort_order, id", Long::class.java, groupId,
        ).filterNotNull()
    }

    private fun count(table: String): Int? = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM $table", Int::class.java)

    private fun awaitLockWait() {
        DriverManager.getConnection(mysql.jdbcUrl, "root", mysql.password).use { connection ->
            repeat(100) {
                connection.createStatement().executeQuery(
                    "SELECT COUNT(*) FROM information_schema.innodb_trx WHERE trx_state = 'LOCK WAIT'",
                ).use {
                    it.next()
                    if (it.getInt(1) > 0) return
                }
                Thread.sleep(100)
            }
        }
        error("잠금 대기가 발생하지 않았습니다")
    }

    companion object {
        private val PRODUCT = """
            {"categoryId": 100, "brandId": 1, "name": "커버 쿠션", "description": "설명",
             "imageUrl": "https://img.example.com/cushion.webp", "status": "HIDDEN",
             "optionGroups": [
                {"name": "용량", "values": [{"name": "50ml"}, {"name": "10ml"}]},
                {"name": "색상", "values": [
                    {"name": "02호", "imageUrl": "https://img.example.com/2.png"}, {"name": "01호", "colorCode": "#F1d3B8"}]}],
             "skus": [
                {"skuCode": "cushion-a", "price": 18000, "stock": 100, "status": "ON_SALE", "optionValues": ["50ml", "01호"]},
                {"skuCode": "cushion-b", "price": 9000, "stock": 0, "status": "STOPPED", "optionValues": ["10ml", "02호"]}]}
        """.trimIndent()

        @Container
        @ServiceConnection
        @JvmStatic
        val mysql = MySQLContainer("mysql:8.4.13")
    }
}
