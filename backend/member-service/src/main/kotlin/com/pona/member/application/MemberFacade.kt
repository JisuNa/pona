package com.pona.member.application

import com.pona.member.domain.exception.BaseException
import com.pona.member.domain.exception.ErrorCode
import com.pona.member.domain.model.Email
import com.pona.member.domain.model.Member
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component

@Component
class MemberFacade(
    private val memberService: MemberService,
    private val passwordEncoder: PasswordEncoder,
) {
    private val dummyHash = passwordEncoder.encode("timing-equalizer")

    fun signUp(email: String, password: String, name: String) {
        val validEmail = Email.of(email)
        val validName = Member.validName(name)
        Member.requireValidPassword(password)
        memberService.addMember(validEmail, validName, passwordEncoder.encode(password)!!)
    }

    fun authenticate(email: String, password: String): Member {
        if (password.encodeToByteArray().size > Member.PASSWORD_MAX_BYTES) throw BaseException(ErrorCode.INVALID_CREDENTIALS)
        val member = runCatching { Email.of(email) }.getOrNull()?.let { memberService.getMemberByEmail(it) }
        val matched = passwordEncoder.matches(password, member?.passwordHash ?: dummyHash)
        return member?.takeIf { matched } ?: throw BaseException(ErrorCode.INVALID_CREDENTIALS)
    }

    fun getMemberForRefresh(memberId: Long): Member =
        memberService.getMember(memberId) ?: throw BaseException(ErrorCode.INVALID_REFRESH_TOKEN)

    fun getMember(memberId: Long): Member =
        memberService.getMember(memberId) ?: throw BaseException(ErrorCode.MEMBER_NOT_FOUND)

    fun withdraw(memberId: Long, password: String) {
        val member = getMember(memberId)
        if (password.encodeToByteArray().size > Member.PASSWORD_MAX_BYTES || !passwordEncoder.matches(password, member.passwordHash)) {
            throw BaseException(ErrorCode.PASSWORD_MISMATCH)
        }
        if (!memberService.deleteMember(memberId)) throw BaseException(ErrorCode.MEMBER_NOT_FOUND)
    }
}
