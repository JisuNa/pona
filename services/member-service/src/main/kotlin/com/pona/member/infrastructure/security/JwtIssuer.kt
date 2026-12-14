package com.pona.member.infrastructure.security

import com.nimbusds.jose.JOSEObjectType
import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.RSASSASigner
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.KeyUse
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.security.KeyFactory
import java.security.interfaces.RSAPrivateCrtKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.RSAPublicKeySpec
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.Date

@Component
class JwtIssuer(
    @Value("\${jwt.private-key}") privateKeyPem: String,
    @Value("\${jwt.issuer}") private val issuer: String,
    @Value("\${jwt.audience}") private val audience: String,
    @Value("\${jwt.access-token-ttl}") val accessTokenTtl: Duration,
) {
    init {
        check(issuer.isNotBlank()) { "jwt.issuer(JWT_ISSUER) 가 비어 있습니다" }
        check(audience.isNotBlank()) { "jwt.audience(JWT_AUDIENCE) 가 비어 있습니다" }
        check(accessTokenTtl >= Duration.ofSeconds(1)) { "jwt.access-token-ttl(JWT_ACCESS_TOKEN_TTL) 은 1초 이상이어야 합니다" }
    }

    private val key = parseRsaKey(privateKeyPem)
    private val signer = RSASSASigner(key)

    /** 공개 키만 담는다. */
    val jwkSet: Map<String, Any> = JWKSet(key.toPublicJWK()).toJSONObject()

    fun issue(memberId: Long): String {
        val now = Instant.now()
        val claims = JWTClaimsSet.Builder()
            .issuer(issuer)
            .audience(audience)
            .subject(memberId.toString())
            .issueTime(Date.from(now))
            .expirationTime(Date.from(now + accessTokenTtl))
            .build()
        val header = JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.keyID).type(JOSEObjectType.JWT).build()
        return SignedJWT(header, claims).apply { sign(signer) }.serialize()
    }

    private companion object {
        /** PKCS#8 PEM. 줄바꿈 없이 한 줄로 넣거나 `\n` 이스케이프를 써도 된다. kid 는 공개 키 thumbprint(RFC 7638). */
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
