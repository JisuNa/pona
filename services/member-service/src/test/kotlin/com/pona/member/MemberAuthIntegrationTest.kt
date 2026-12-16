package com.pona.member

import com.jayway.jsonpath.JsonPath
import com.nimbusds.jose.crypto.RSASSAVerifier
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jwt.SignedJWT
import com.pona.member.infrastructure.persistence.Members
import com.pona.member.infrastructure.persistence.RefreshTokens
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.update
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.migration.jdbc.MigrationUtils
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.time.LocalDateTime
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.Base64
import java.util.Date

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class MemberAuthIntegrationTest(@Autowired private val mockMvc: MockMvc) {

    @Test
    fun `Flyway 스키마와 Exposed Table 정의가 일치한다`() {
        val diff = transaction { MigrationUtils.statementsRequiredForDatabaseMigration(Members, RefreshTokens, withLogs = false) }
        assertEquals(emptyList<String>(), diff)
    }

    @Test
    fun `글자나 숫자가 없는 이름은 400으로 거절한다`() {
        listOf("\\u200B", "\\u0301").forEach { name ->
            mockMvc.post("/members") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"email":"blank@example.com","password":"password123","name":"$name"}"""
            }.andExpect { status { isBadRequest() } }
        }
        mockMvc.post("/members") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"supplementary@example.com","password":"password123","name":"𠮷"}"""
        }.andExpect { status { isOk() } }
    }

    @Test
    fun `요청 객체 검증에 실패하면 공통 에러 응답을 반환한다`() {
        mockMvc.post("/members") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"valid@example.com","password":"password123","name":" "}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_INPUT") }
            jsonPath("$.message") { value("이름을 입력해야 합니다") }
        }
    }

    @Test
    fun `읽을 수 없는 요청 본문은 공통 에러 응답을 반환한다`() {
        listOf(
            """{"email":"valid@example.com","password":"password123"}""",
            """{"email":null,"password":"password123","name":"이름"}""",
            """{"email":""",
        ).forEach { body ->
            mockMvc.post("/members") {
                contentType = MediaType.APPLICATION_JSON
                content = body
            }.andExpect {
                status { isBadRequest() }
                jsonPath("$.code") { value("INVALID_INPUT") }
                jsonPath("$.message") { value("요청 본문을 읽을 수 없습니다. 필수 값과 JSON 형식을 확인해 주세요") }
            }
        }
    }

    @Test
    fun `로그인 비밀번호는 UTF-8 72바이트까지만 받아 BCrypt 절단 비교를 막는다`() {
        val password72 = "가".repeat(24)
        mockMvc.post("/members") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"bound@example.com","password":"$password72","name":"경계"}"""
        }.andExpect { status { isOk() } }

        fun login(password: String) = mockMvc.post("/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"bound@example.com","password":"$password"}"""
        }
        login(password72).andExpect { status { isOk() } }
        login(password72 + "a").andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `가입 후 로그인한 토큰은 JWKS 공개 키로 서명 검증된다`() {
        val signUp = """{"email":" Flow@Example.com ","password":"password123","name":"테스터"}"""
        mockMvc.post("/members") { contentType = MediaType.APPLICATION_JSON; content = signUp }
            .andExpect { status { isOk() }; jsonPath("$.code") { value("200.1") }; jsonPath("$.data") { doesNotExist() } }
        mockMvc.post("/members") { contentType = MediaType.APPLICATION_JSON; content = signUp }
            .andExpect { status { isConflict() }; jsonPath("$.code") { value("DUPLICATE_EMAIL") } }

        fun login(email: String, password: String) = mockMvc.post("/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"$email","password":"$password"}"""
        }
        val wrongPassword = login("flow@example.com", "wrong-password").andExpect { status { isUnauthorized() } }
            .andReturn().response.contentAsString
        val unknownEmail = login("nobody@example.com", "password123").andExpect { status { isUnauthorized() } }
            .andReturn().response.contentAsString
        assertEquals(wrongPassword, unknownEmail)

        val token = login("flow@example.com", "password123").andExpect { status { isOk() } }
            .andReturn().response.contentAsString.let { JsonPath.read<String>(it, "$.data.accessToken") }
        val jwks = mockMvc.get("/.well-known/jwks.json").andExpect { status { isOk() } }
            .andReturn().response.contentAsString.let(JWKSet::parse)

        val jwt = SignedJWT.parse(token)
        val key = jwks.getKeyByKeyId(jwt.header.keyID).toRSAKey()
        assertFalse(key.isPrivate)
        assertTrue(jwt.verify(RSASSAVerifier(key)))
        with(jwt.jwtClaimsSet) {
            assertEquals("pona-member-service", issuer)
            assertEquals(listOf("pona"), audience)
            assertTrue(subject.toLong() > 0)
            assertTrue(expirationTime.after(Date()))
        }
    }

    @Test
    fun `리프레시 토큰은 한 번만 쓸 수 있고 새 토큰 쌍을 받는다`() {
        val first = signUpAndLogin("rotate@example.com")
        val second = refresh(first.refreshToken).andExpect { status { isOk() } }.andReturn().response.contentAsString.let(::tokens)
        assertEquals(SignedJWT.parse(first.accessToken).jwtClaimsSet.subject, SignedJWT.parse(second.accessToken).jwtClaimsSet.subject)
        assertTrue(second.refreshToken != first.refreshToken)

        refresh(first.refreshToken).andExpect { status { isUnauthorized() }; jsonPath("$.code") { value("INVALID_REFRESH_TOKEN") } }
        refresh("unknown").andExpect { status { isUnauthorized() }; jsonPath("$.code") { value("INVALID_REFRESH_TOKEN") } }
        refresh(second.refreshToken).andExpect { status { isOk() } }
    }

    @Test
    fun `만료된 리프레시 토큰은 거절한다`() {
        val token = signUpAndLogin("expired@example.com").refreshToken
        val hash = MessageDigest.getInstance("SHA-256").digest(token.encodeToByteArray())
        transaction {
            RefreshTokens.update({ RefreshTokens.tokenHash eq hash }) { it[expiresAt] = LocalDateTime.now().minusYears(1) }
        }
        refresh(token).andExpect { status { isUnauthorized() }; jsonPath("$.code") { value("INVALID_REFRESH_TOKEN") } }
    }

    @Test
    fun `같은 리프레시 토큰으로 동시에 요청하면 하나만 성공한다`() {
        val token = signUpAndLogin("race@example.com").refreshToken
        val threads = 10
        val start = CountDownLatch(1)
        val statuses = Executors.newFixedThreadPool(threads).use { pool ->
            (1..threads).map { pool.submit<Int> { start.await(); refresh(token).andReturn().response.status } }
                .also { start.countDown() }
                .map { it.get() }
        }
        assertEquals(1, statuses.count { it == 200 }, "$statuses")
        assertEquals(threads - 1, statuses.count { it == 401 }, "$statuses")
    }

    private class Tokens(val accessToken: String, val refreshToken: String)

    private fun tokens(body: String) = Tokens(JsonPath.read(body, "$.data.accessToken"), JsonPath.read(body, "$.data.refreshToken"))

    private fun signUpAndLogin(email: String): Tokens {
        mockMvc.post("/members") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"$email","password":"password123","name":"테스터"}"""
        }.andExpect { status { isOk() } }
        return mockMvc.post("/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"$email","password":"password123"}"""
        }.andExpect { status { isOk() } }.andReturn().response.contentAsString.let(::tokens)
    }

    private fun refresh(token: String) = mockMvc.post("/auth/refresh") {
        contentType = MediaType.APPLICATION_JSON
        content = """{"refreshToken":"$token"}"""
    }

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val mysql = MySQLContainer("mysql:8.4.13")

        @DynamicPropertySource
        @JvmStatic
        fun jwtKey(registry: DynamicPropertyRegistry) {
            val key = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair().private
            registry.add("jwt.private-key") { Base64.getEncoder().encodeToString(key.encoded) }
        }
    }
}
