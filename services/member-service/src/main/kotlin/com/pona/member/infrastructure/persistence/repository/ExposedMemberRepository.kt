package com.pona.member.infrastructure.persistence.repository

import com.pona.member.domain.repository.MemberRepository
import com.pona.member.domain.exception.BaseException
import com.pona.member.domain.exception.ErrorCode
import com.pona.member.domain.model.Email
import com.pona.member.domain.model.Member
import com.pona.member.infrastructure.persistence.entity.Members
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.exceptions.ExposedSQLException
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.springframework.stereotype.Component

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
            if (e.errorCode == MYSQL_DUPLICATE_ENTRY) throw BaseException(ErrorCode.DUPLICATE_EMAIL)
            throw e
        }
        return Member(id.toLong(), email, name, passwordHash)
    }

    override fun findByEmail(email: Email): Member? =
        Members.selectAll().where { Members.email eq email.value }.singleOrNull()?.let {
            Member(it[Members.id].toLong(), Email.of(it[Members.email]), it[Members.name], it[Members.passwordHash])
        }

    private companion object {
        const val MYSQL_DUPLICATE_ENTRY = 1062
    }
}
