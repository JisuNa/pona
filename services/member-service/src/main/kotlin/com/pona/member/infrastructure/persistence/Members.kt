package com.pona.member.infrastructure.persistence

import com.pona.member.domain.Email
import com.pona.member.domain.Member
import org.jetbrains.exposed.v1.core.Table

object Members : Table("members") {
    val id = long("id").autoIncrement()
    val email = varchar("email", Email.MAX_LENGTH).uniqueIndex("uk_members_email")
    val name = varchar("name", Member.NAME_MAX_LENGTH)
    val passwordHash = varchar("password_hash", 100)
    override val primaryKey = PrimaryKey(id)
}
