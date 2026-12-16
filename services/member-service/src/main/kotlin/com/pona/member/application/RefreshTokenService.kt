package com.pona.member.application

import com.pona.member.domain.exception.BaseException
import com.pona.member.domain.exception.ErrorCode
import com.pona.member.domain.repository.RefreshTokenRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.util.Base64

@Service
class RefreshTokenService(
    private val refreshTokens: RefreshTokenRepository,
    @Value("\${jwt.refresh-token-ttl}") private val ttl: Duration,
) {
    init {
        check(ttl >= Duration.ofSeconds(1)) { "jwt.refresh-token-ttl(JWT_REFRESH_TOKEN_TTL) 은 1초 이상이어야 합니다" }
    }

    private val random = SecureRandom()

    @Transactional
    fun issue(memberId: Long): String {
        val token = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also(random::nextBytes))
        refreshTokens.create(memberId, hash(token), Instant.now() + ttl)
        return token
    }

    @Transactional
    fun rotate(token: String): Pair<Long, String> {
        val memberId = refreshTokens.consume(hash(token), Instant.now()) ?: throw BaseException(ErrorCode.INVALID_REFRESH_TOKEN)
        return memberId to issue(memberId)
    }

    private fun hash(token: String): ByteArray = MessageDigest.getInstance("SHA-256").digest(token.encodeToByteArray())
}
