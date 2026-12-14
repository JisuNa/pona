package com.pona.member.application.port.out

import com.pona.member.domain.Email
import com.pona.member.domain.Member

interface MemberRepository {
    fun create(email: Email, name: String, passwordHash: String): Member

    fun findByEmail(email: Email): Member?
}
