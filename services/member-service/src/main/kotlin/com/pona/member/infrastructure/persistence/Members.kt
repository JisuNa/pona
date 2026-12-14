package com.pona.member.infrastructure.persistence

import com.pona.member.domain.model.Email
import com.pona.member.domain.model.Member
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.lowerCase
import org.jetbrains.exposed.v1.core.neq
import org.jetbrains.exposed.v1.core.trim
import org.jetbrains.exposed.v1.javatime.CurrentDateTime
import org.jetbrains.exposed.v1.javatime.datetime

object Members : Table("members") {
    val id = long("id").autoIncrement().comment("회원 ID")
    val email = varchar("email", Email.MAX_LENGTH).comment("로그인 이메일. 앱에서 trim + 소문자 정규화 후 저장, 대소문자 구분 비교").uniqueIndex("uk_members_email")
    val name = varchar("name", Member.NAME_MAX_LENGTH).comment("회원 이름. 앞뒤 공백 제거, 1~50자")
    val passwordHash = varchar("password_hash", 100).comment("BCrypt 해시")
    val createdAt = datetime("created_at").defaultExpression(CurrentDateTime).comment("가입 시각(UTC)")
    override val primaryKey = PrimaryKey(id)

    init {
        check("ck_members_email_normalized") { (email eq email.trim().lowerCase()) and (email neq "") }
        check("ck_members_name_not_blank") { (name eq name.trim()) and (name neq "") }
    }
}
