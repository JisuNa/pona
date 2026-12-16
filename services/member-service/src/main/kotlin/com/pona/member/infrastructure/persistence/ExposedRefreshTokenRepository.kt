package com.pona.member.infrastructure.persistence

import com.pona.member.domain.repository.RefreshTokenRepository
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.springframework.stereotype.Component
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

@Component
class ExposedRefreshTokenRepository : RefreshTokenRepository {

    override fun create(memberId: Long, tokenHash: ByteArray, expiresAt: Instant) {
        RefreshTokens.insert {
            it[RefreshTokens.memberId] = memberId.toULong()
            it[RefreshTokens.tokenHash] = tokenHash
            it[RefreshTokens.expiresAt] = LocalDateTime.ofInstant(expiresAt, ZoneOffset.UTC)
        }
    }

    override fun consume(tokenHash: ByteArray, now: Instant): Long? {
        val row = RefreshTokens.select(RefreshTokens.memberId, RefreshTokens.expiresAt).where { RefreshTokens.tokenHash eq tokenHash }
            .singleOrNull() ?: return null
        val deleted = RefreshTokens.deleteWhere { RefreshTokens.tokenHash eq tokenHash }
        return row[RefreshTokens.memberId].toLong().takeIf { deleted == 1 && row[RefreshTokens.expiresAt] > LocalDateTime.ofInstant(now, ZoneOffset.UTC) }
    }
}
