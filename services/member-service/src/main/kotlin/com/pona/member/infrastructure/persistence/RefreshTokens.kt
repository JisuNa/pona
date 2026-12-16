package com.pona.member.infrastructure.persistence

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.javatime.CurrentDateTime
import org.jetbrains.exposed.v1.javatime.datetime

object RefreshTokens : Table("refresh_tokens") {
    val id = ulong("id").autoIncrement().comment("리프레시 토큰 식별자")
    val memberId = reference("member_id", Members.id, fkName = "fk_refresh_tokens_member_id").comment("토큰을 발급받은 회원")
    val tokenHash = binary("token_hash", 32).comment("토큰의 SHA-256 해시(원문은 저장하지 않음)").uniqueIndex("uk_refresh_tokens_token_hash")
    val expiresAt = datetime("expires_at").comment("만료 일시(UTC)")
    val createdAt = datetime("created_at").defaultExpression(CurrentDateTime).comment("발급 일시(UTC)")
    override val primaryKey = PrimaryKey(id)
}
