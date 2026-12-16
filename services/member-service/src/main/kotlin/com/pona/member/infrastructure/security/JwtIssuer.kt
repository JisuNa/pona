package com.pona.member.infrastructure.security

import com.nimbusds.jose.JOSEException
import com.nimbusds.jose.JOSEObjectType
import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.RSASSASigner
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.KeyUse
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.nimbusds.jose.proc.BadJOSEException
import com.nimbusds.jose.proc.JWSVerificationKeySelector
import com.nimbusds.jose.proc.SecurityContext
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import com.nimbusds.jwt.proc.DefaultJWTClaimsVerifier
import com.nimbusds.jwt.proc.DefaultJWTProcessor
import com.pona.member.application.port.out.TokenIssuer
import com.pona.member.domain.exception.BaseException
import com.pona.member.domain.exception.ErrorCode
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.security.KeyFactory
import java.security.interfaces.RSAPrivateCrtKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.RSAPublicKeySpec
import java.text.ParseException
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.Date

@Component
class JwtIssuer(
    @Value("\${jwt.private-key}") privateKeyPem: String,
    @Value("\${jwt.issuer}") private val issuer: String,
    @Value("\${jwt.audience}") private val audience: String,
    @Value("\${jwt.access-token-ttl}") override val accessTokenTtl: Duration,
    @Value("\${jwt.refresh-token-ttl}") private val refreshTokenTtl: Duration,
) : TokenIssuer {
    init {
        check(issuer.isNotBlank()) { "jwt.issuer(JWT_ISSUER) 가 비어 있습니다" }
        check(audience.isNotBlank()) { "jwt.audience(JWT_AUDIENCE) 가 비어 있습니다" }
        check(accessTokenTtl >= Duration.ofSeconds(1)) { "jwt.access-token-ttl(JWT_ACCESS_TOKEN_TTL) 은 1초 이상이어야 합니다" }
        check(refreshTokenTtl >= Duration.ofSeconds(1)) { "jwt.refresh-token-ttl(JWT_REFRESH_TOKEN_TTL) 은 1초 이상이어야 합니다" }
    }

    private val key = parseRsaKey(privateKeyPem)
    private val signer = RSASSASigner(key)
    private val refreshAudience = "$audience-refresh"
    private val refreshProcessor = DefaultJWTProcessor<SecurityContext>().apply {
        jwsKeySelector = JWSVerificationKeySelector(JWSAlgorithm.RS256, ImmutableJWKSet(JWKSet(key.toPublicJWK())))
        jwtClaimsSetVerifier = DefaultJWTClaimsVerifier(
            JWTClaimsSet.Builder().issuer(issuer).audience(refreshAudience).build(),
            setOf("sub", "exp"),
        )
    }

    override val jwkSet: Map<String, Any> = JWKSet(key.toPublicJWK()).toJSONObject()

    override fun issue(memberId: Long): String = sign(memberId, audience, accessTokenTtl)

    override fun issueRefresh(memberId: Long): String = sign(memberId, refreshAudience, refreshTokenTtl)

    override fun verifyRefresh(token: String): Long =
        try {
            refreshProcessor.process(token, null).subject.toLongOrNull()
        } catch (_: ParseException) {
            null
        } catch (_: BadJOSEException) {
            null
        } catch (_: JOSEException) {
            null
        } ?: throw BaseException(ErrorCode.INVALID_REFRESH_TOKEN)

    private fun sign(memberId: Long, audience: String, ttl: Duration): String {
        val now = Instant.now()
        val claims = JWTClaimsSet.Builder()
            .issuer(issuer)
            .audience(audience)
            .subject(memberId.toString())
            .issueTime(Date.from(now))
            .expirationTime(Date.from(now + ttl))
            .build()
        val header = JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.keyID).type(JOSEObjectType.JWT).build()
        return SignedJWT(header, claims).apply { sign(signer) }.serialize()
    }

    private companion object {
        fun parseRsaKey(pem: String): RSAKey {
            check(pem.isNotBlank()) {
                "JWT_PRIVATE_KEY 가 비어 있습니다. 서명 키 없이는 기동하지 않습니다 (.env.example 참고)"
            }
            val der = Base64.getDecoder().decode(
                pem.replace("\\n", "").replace(Regex("-----(BEGIN|END) PRIVATE KEY-----|\\s"), "")
            )
            val factory = KeyFactory.getInstance("RSA")
            val private = factory.generatePrivate(PKCS8EncodedKeySpec(der)) as RSAPrivateCrtKey
            check(private.modulus.bitLength() >= 2048) { "RSA 키는 2048비트 이상이어야 합니다" }
            val public = factory.generatePublic(RSAPublicKeySpec(private.modulus, private.publicExponent)) as RSAPublicKey
            return RSAKey.Builder(public)
                .privateKey(private)
                .keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.RS256)
                .keyIDFromThumbprint()
                .build()
        }
    }
}
