package com.pona.member

import com.jayway.jsonpath.JsonPath
import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.RSASSASigner
import com.nimbusds.jose.crypto.RSASSAVerifier
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import com.pona.member.infrastructure.persistence.entity.Members
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.migration.jdbc.MigrationUtils
import org.junit.jupiter.api.Assertions.assertEquals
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
import java.security.PrivateKey
import java.security.interfaces.RSAPublicKey
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.Date

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class MemberAuthIntegrationTest(@Autowired private val mockMvc: MockMvc) {

    @Test
    fun `Flyway 스키마와 Exposed Table 정의가 일치한다`() {
        val diff = transaction { MigrationUtils.statementsRequiredForDatabaseMigration(Members, withLogs = false) }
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
    fun `JSON이 아닌 Content-Type은 공통 에러 응답을 반환한다`() {
        mockMvc.post("/members") {
            contentType = MediaType.TEXT_PLAIN
            content = """{"email":"valid@example.com","password":"password123","name":"이름"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_INPUT") }
            jsonPath("$.status") { value(400) }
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
    fun `가입 후 로그인한 토큰은 공개 키로 서명 검증된다`() {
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
        val jwt = SignedJWT.parse(token)
        assertTrue(jwt.verify(RSASSAVerifier(keyPair.public as RSAPublicKey)))
        with(jwt.jwtClaimsSet) {
            assertEquals("pona-member-service", issuer)
            assertEquals(listOf("pona"), audience)
            assertTrue(subject.toLong() > 0)
            assertTrue(expirationTime.after(Date()))
        }
    }

    @Test
    fun `리프레시 토큰으로 새 access 토큰만 받는다`() {
        val login = signUpAndLogin("refresh@example.com")
        with(SignedJWT.parse(login.refreshToken).jwtClaimsSet) {
            assertEquals("pona-member-service", issuer)
            assertEquals(listOf("pona-refresh"), audience)
            assertEquals(SignedJWT.parse(login.accessToken).jwtClaimsSet.subject, subject)
            assertEquals(Duration.ofDays(14), Duration.between(issueTime.toInstant(), expirationTime.toInstant()))
        }

        val body = refresh(login.refreshToken).andExpect {
            status { isOk() }
            jsonPath("$.data.expiresIn") { value(1800) }
            jsonPath("$.data.refreshToken") { doesNotExist() }
        }.andReturn().response.contentAsString
        with(SignedJWT.parse(JsonPath.read<String>(body, "$.data.accessToken")).jwtClaimsSet) {
            assertEquals(listOf("pona"), audience)
            assertEquals(SignedJWT.parse(login.accessToken).jwtClaimsSet.subject, subject)
        }
    }

    @Test
    fun `access 토큰이나 위조, 만료된 토큰으로는 재발급하지 않는다`() {
        val login = signUpAndLogin("reject@example.com")
        val kid = SignedJWT.parse(login.refreshToken).header.keyID
        val memberId = memberId(login)
        val otherKey = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair().private
        val now = Instant.now()
        listOf(
            login.accessToken,
            "garbage",
            mint(otherKey, kid, memberId, "pona-member-service", now + Duration.ofMinutes(10)),
            mint(keyPair.private, kid, memberId, "other-issuer", now + Duration.ofMinutes(10)),
            mint(keyPair.private, kid, memberId, "pona-member-service", now - Duration.ofMinutes(10)),
        ).forEach { token ->
            refresh(token).andExpect { status { isUnauthorized() }; jsonPath("$.code") { value("INVALID_REFRESH_TOKEN") } }
        }
        refresh(mint(keyPair.private, kid, memberId, "pona-member-service", now + Duration.ofMinutes(10))).andExpect { status { isOk() } }
    }

    @Test
    fun `공백뿐인 비밀번호로는 가입할 수 없다`() {
        listOf(" ".repeat(8), "\u3000".repeat(8)).forEach { password ->
            mockMvc.post("/members") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"email":"blank-password@example.com","password":"$password","name":"테스터"}"""
            }.andExpect {
                status { isBadRequest() }
                jsonPath("$.code") { value("INVALID_INPUT") }
                jsonPath("$.message") { value("비밀번호를 입력해야 합니다") }
            }
        }
    }

    @Test
    fun `내 정보를 조회한다`() {
        val before = Instant.now()
        val memberId = memberId(signUpAndLogin("me@example.com"))
        val body = me(memberId).andExpect {
            status { isOk() }
            jsonPath("$.code") { value("200.1") }
            jsonPath("$.data.length()") { value(4) }
            jsonPath("$.data.id") { value(memberId.toLong()) }
            jsonPath("$.data.email") { value("me@example.com") }
            jsonPath("$.data.name") { value("테스터") }
        }.andReturn().response.contentAsString
        val createdAt = JsonPath.read<String>(body, "$.data.createdAt")
        assertTrue(createdAt.endsWith("Z"))
        assertTrue(Duration.between(before, Instant.parse(createdAt)).abs() < Duration.ofMinutes(1))
    }

    @Test
    fun `회원 헤더가 없거나 숫자가 아니면 401, 없는 회원이면 404를 반환한다`() {
        listOf(null, "", "abc", "1.5", "99999999999999999999").forEach { memberId ->
            listOf(me(memberId), withdraw(memberId, "password123"), withdraw(memberId, " ")).forEach {
                it.andExpect {
                    status { isUnauthorized() }
                    jsonPath("$.code") { value("UNAUTHORIZED") }
                    jsonPath("$.status") { value(401) }
                }
            }
        }
        listOf("0", "-1", Long.MAX_VALUE.toString()).forEach { memberId ->
            listOf(me(memberId), withdraw(memberId, "password123")).forEach {
                it.andExpect {
                    status { isNotFound() }
                    jsonPath("$.code") { value("MEMBER_NOT_FOUND") }
                }
            }
        }
    }

    @Test
    fun `탈퇴하면 본인 행만 삭제되고 리프레시 토큰을 거부한다`() {
        val login = signUpAndLogin("withdraw@example.com")
        val memberId = memberId(login)
        val otherId = memberId(signUpAndLogin("stay@example.com"))

        withdraw(memberId, "password123").andExpect {
            status { isOk() }
            jsonPath("$.code") { value("200.1") }
            jsonPath("$.data") { doesNotExist() }
        }

        me(memberId).andExpect { status { isNotFound() }; jsonPath("$.code") { value("MEMBER_NOT_FOUND") } }
        withdraw(memberId, "password123").andExpect { status { isNotFound() }; jsonPath("$.code") { value("MEMBER_NOT_FOUND") } }
        refresh(login.refreshToken).andExpect { status { isUnauthorized() }; jsonPath("$.code") { value("INVALID_REFRESH_TOKEN") } }
        me(otherId).andExpect { status { isOk() } }
        signUpAndLogin("withdraw@example.com")
    }

    @Test
    fun `탈퇴 비밀번호가 비었거나 일치하지 않으면 400이고 회원은 남는다`() {
        val password72 = "가".repeat(24)
        val memberId = memberId(signUpAndLogin("keep@example.com", password72))

        listOf("", "   ", "\u3000").forEach { password ->
            withdraw(memberId, password).andExpect { status { isBadRequest() }; jsonPath("$.code") { value("INVALID_INPUT") } }
        }
        listOf("wrong-password", password72 + "a").forEach { password ->
            withdraw(memberId, password).andExpect { status { isBadRequest() }; jsonPath("$.code") { value("PASSWORD_MISMATCH") } }
        }
        me(memberId).andExpect { status { isOk() } }
        withdraw(memberId, password72).andExpect { status { isOk() } }
    }

    private fun me(memberId: String?) = mockMvc.get("/members/me") {
        memberId?.let { header("X-Member-Id", it) }
    }

    private fun withdraw(memberId: String?, password: String) = mockMvc.post("/members/me/withdraw") {
        memberId?.let { header("X-Member-Id", it) }
        contentType = MediaType.APPLICATION_JSON
        content = """{"password":"$password"}"""
    }

    private fun memberId(tokens: Tokens): String = SignedJWT.parse(tokens.accessToken).jwtClaimsSet.subject

    private fun mint(key: PrivateKey, kid: String, subject: String, issuer: String, expiresAt: Instant): String {
        val claims = JWTClaimsSet.Builder()
            .issuer(issuer)
            .audience("pona-refresh")
            .subject(subject)
            .expirationTime(Date.from(expiresAt))
            .build()
        return SignedJWT(JWSHeader.Builder(JWSAlgorithm.RS256).keyID(kid).build(), claims)
            .apply { sign(RSASSASigner(key)) }.serialize()
    }

    private class Tokens(val accessToken: String, val refreshToken: String)

    private fun tokens(body: String) = Tokens(JsonPath.read(body, "$.data.accessToken"), JsonPath.read(body, "$.data.refreshToken"))

    private fun signUpAndLogin(email: String, password: String = "password123"): Tokens {
        mockMvc.post("/members") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"$email","password":"$password","name":"테스터"}"""
        }.andExpect { status { isOk() } }
        return mockMvc.post("/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"$email","password":"$password"}"""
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

        private val keyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()

        @DynamicPropertySource
        @JvmStatic
        fun jwtKey(registry: DynamicPropertyRegistry) {
            registry.add("jwt.private-key") { Base64.getEncoder().encodeToString(keyPair.private.encoded) }
        }
    }
}
