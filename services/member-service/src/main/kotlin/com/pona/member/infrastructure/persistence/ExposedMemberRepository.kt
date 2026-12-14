package com.pona.member.infrastructure.persistence

import com.pona.member.application.port.out.MemberRepository
import com.pona.member.domain.DuplicateEmailException
import com.pona.member.domain.Email
import com.pona.member.domain.Member
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.exceptions.ExposedSQLException
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

object Members : Table("members") {
    val id = long("id").autoIncrement()
    val email = varchar("email", Email.MAX_LENGTH).uniqueIndex("uk_members_email")
    val name = varchar("name", Member.NAME_MAX_LENGTH)
    val passwordHash = varchar("password_hash", 100)
    override val primaryKey = PrimaryKey(id)
}

@Component
class ExposedMemberRepository : MemberRepository {

    override fun create(email: Email, name: String, passwordHash: String): Member {
        val id = try {
            Members.insert {
                it[Members.email] = email.value
                it[Members.name] = name
                it[Members.passwordHash] = passwordHash
            } get Members.id
        } catch (e: ExposedSQLException) {
            if (e.errorCode == MYSQL_DUPLICATE_ENTRY) throw DuplicateEmailException()
            throw e
        }
        return Member(id, email, name, passwordHash)
    }

    @Transactional(readOnly = true)
    override fun findByEmail(email: Email): Member? =
        Members.selectAll().where { Members.email eq email.value }.singleOrNull()?.let {
            Member(it[Members.id], Email.of(it[Members.email]), it[Members.name], it[Members.passwordHash])
        }

    private companion object {
        const val MYSQL_DUPLICATE_ENTRY = 1062
    }
}
