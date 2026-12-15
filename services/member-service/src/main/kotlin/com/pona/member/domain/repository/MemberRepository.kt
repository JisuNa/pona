package com.pona.member.domain.repository

import com.pona.member.domain.model.Email
import com.pona.member.domain.model.Member

interface MemberRepository {
    fun create(email: Email, name: String, passwordHash: String): Member

    fun findByEmail(email: Email): Member?
}
