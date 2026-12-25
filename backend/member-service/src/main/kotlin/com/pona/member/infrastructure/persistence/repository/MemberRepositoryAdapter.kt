package com.pona.member.infrastructure.persistence.repository

import com.pona.member.domain.repository.MemberRepository
import com.pona.member.domain.exception.BaseException
import com.pona.member.domain.exception.ErrorCode
import com.pona.member.domain.model.Email
import com.pona.member.domain.model.Member
import com.pona.member.infrastructure.persistence.entity.Members
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.exceptions.ExposedSQLException
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.springframework.stereotype.Component
import java.time.ZoneOffset

@Component
class MemberRepositoryAdapter : MemberRepository {

    override fun create(email: Email, name: String, passwordHash: String) {
        try {
            Members.insert {
                it[Members.email] = email.value
                it[Members.name] = name
                it[Members.passwordHash] = passwordHash
            }
        } catch (e: ExposedSQLException) {
            if (e.errorCode == MYSQL_DUPLICATE_ENTRY) throw BaseException(ErrorCode.DUPLICATE_EMAIL)
            throw e
        }
    }

    override fun findByEmail(email: Email): Member? =
        Members.selectAll().where { Members.email eq email.value }.singleOrNull()?.toMember()

    override fun findById(id: Long): Member? =
        Members.selectAll().where { Members.id eq id.toULong() }.singleOrNull()?.toMember()

    override fun delete(id: Long): Boolean = Members.deleteWhere { Members.id eq id.toULong() } > 0

    private fun ResultRow.toMember() = Member(
        this[Members.id].toLong(),
        Email.of(this[Members.email]),
        this[Members.name],
        this[Members.passwordHash],
        this[Members.createdAt].toInstant(ZoneOffset.UTC),
    )

    private companion object {
        const val MYSQL_DUPLICATE_ENTRY = 1062
    }
}
