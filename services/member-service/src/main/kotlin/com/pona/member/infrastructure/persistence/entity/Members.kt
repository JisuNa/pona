package com.pona.member.infrastructure.persistence.entity

import com.pona.member.domain.model.Email
import com.pona.member.domain.model.Member
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.javatime.CurrentDateTime
import org.jetbrains.exposed.v1.javatime.datetime

object Members : Table("members") {
    val id = ulong("id").autoIncrement().comment("회원 식별자")
    val email = varchar("email", Email.MAX_LENGTH).comment("로그인에 사용하는 이메일 주소(소문자로 저장)").uniqueIndex("uk_members_email")
    val name = varchar("name", Member.NAME_MAX_LENGTH).comment("회원 이름")
    val passwordHash = varchar("password_hash", 100).comment("비밀번호 해시")
    val createdAt = datetime("created_at").defaultExpression(CurrentDateTime).comment("가입 일시(UTC)")
    override val primaryKey = PrimaryKey(id)
}
