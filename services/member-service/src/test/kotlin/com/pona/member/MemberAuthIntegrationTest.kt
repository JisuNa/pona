package com.pona.member

import com.jayway.jsonpath.JsonPath
import com.nimbusds.jose.crypto.RSASSAVerifier
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jwt.SignedJWT
import com.pona.member.infrastructure.persistence.Members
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
import java.util.Base64
import java.util.Date

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class MemberAuthIntegrationTest(@Autowired private val mockMvc: MockMvc) {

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

    @Test
    fun `Flyway 스키마와 Exposed Table 정의가 일치한다`() {
        val diff = transaction { MigrationUtils.statementsRequiredForDatabaseMigration(Members, withLogs = false) }
        assertEquals(emptyList<String>(), diff)
    }

    @Test
    fun `가입 후 로그인한 토큰은 JWKS 공개 키로 서명 검증된다`() {
        val signUp = """{"email":" Flow@Example.com ","password":"password123","name":"테스터"}"""
        mockMvc.post("/members") { contentType = MediaType.APPLICATION_JSON; content = signUp }
            .andExpect { status { isCreated() }; jsonPath("$.email") { value("flow@example.com") } }
        mockMvc.post("/members") { contentType = MediaType.APPLICATION_JSON; content = signUp }
            .andExpect { status { isConflict() } }

        fun login(email: String, password: String) = mockMvc.post("/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"$email","password":"$password"}"""
        }
        val wrongPassword = login("flow@example.com", "wrong-password").andExpect { status { isUnauthorized() } }
            .andReturn().response.contentAsString
        val unknownEmail = login("nobody@example.com", "password123").andExpect { status { isUnauthorized() } }
            .andReturn().response.contentAsString
        assertEquals(wrongPassword.replace("nobody", "x"), unknownEmail.replace("nobody", "x"))

        val token = login("flow@example.com", "password123").andExpect { status { isOk() } }
            .andReturn().response.contentAsString.let { JsonPath.read<String>(it, "$.accessToken") }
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
}
