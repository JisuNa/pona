package com.pona.member.application

import com.pona.member.domain.repository.MemberRepository
import com.pona.member.domain.model.Email
import com.pona.member.domain.model.Member
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class MemberService(
    private val memberRepository: MemberRepository,
) {
    @Transactional
    fun addMember(email: Email, name: String, passwordHash: String) = memberRepository.create(email, name, passwordHash)

    @Transactional(readOnly = true)
    fun getMemberByEmail(email: Email): Member? = memberRepository.findByEmail(email)

    @Transactional(readOnly = true)
    fun getMember(id: Long): Member? = memberRepository.findById(id)

    @Transactional
    fun deleteMember(id: Long): Boolean = memberRepository.delete(id)
}
