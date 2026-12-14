package com.pona.member.application

import com.pona.member.application.port.out.MemberRepository
import com.pona.member.domain.Email
import com.pona.member.domain.Member
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class MemberService(
    private val members: MemberRepository,
) {
    @Transactional
    fun create(email: Email, name: String, passwordHash: String): Member = members.create(email, name, passwordHash)

    @Transactional(readOnly = true)
    fun findByEmail(email: Email): Member? = members.findByEmail(email)
}
