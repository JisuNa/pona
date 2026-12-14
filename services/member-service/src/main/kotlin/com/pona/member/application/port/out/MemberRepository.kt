package com.pona.member.application.port.out

import com.pona.member.domain.Email
import com.pona.member.domain.Member

interface MemberRepository {
    /** @throws com.pona.member.domain.DuplicateEmailException 이메일 unique 제약 위반 시 */
    fun create(email: Email, name: String, passwordHash: String): Member

    fun findByEmail(email: Email): Member?
}
