package com.pona.member.domain.repository

import java.time.Instant

interface RefreshTokenRepository {
    fun create(memberId: Long, tokenHash: ByteArray, expiresAt: Instant)

    fun consume(tokenHash: ByteArray, now: Instant): Long?
}
