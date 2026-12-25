package com.pona.member.application

import com.pona.member.domain.repository.MemberRepository
import com.pona.member.domain.model.Email
import com.pona.member.domain.model.Member
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class MemberService(
    private val members: MemberRepository,
) {
    @Transactional
    fun create(email: Email, name: String, passwordHash: String) = members.create(email, name, passwordHash)

    @Transactional(readOnly = true)
    fun findByEmail(email: Email): Member? = members.findByEmail(email)

    @Transactional(readOnly = true)
    fun findById(id: Long): Member? = members.findById(id)

    @Transactional
    fun delete(id: Long): Boolean = members.delete(id)
}
