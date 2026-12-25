package com.pona.member.domain.repository

import com.pona.member.domain.model.Email
import com.pona.member.domain.model.Member

interface MemberRepository {
    fun create(email: Email, name: String, passwordHash: String)

    fun findByEmail(email: Email): Member?

    fun findById(id: Long): Member?

    fun delete(id: Long): Boolean
}
