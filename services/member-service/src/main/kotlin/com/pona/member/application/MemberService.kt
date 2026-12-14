package com.pona.member.application

import com.pona.member.application.port.out.MemberRepository
import com.pona.member.domain.Email
import com.pona.member.domain.Member
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class MemberService(
    private val members: MemberRepository,
    private val passwordEncoder: PasswordEncoder,
) {
    // 존재하지 않는 이메일도 같은 비용의 해시 비교를 거치게 해 응답 시간으로 가입 여부가 드러나지 않게 한다.
    private val dummyHash = passwordEncoder.encode("timing-equalizer")

    @Transactional
    fun signUp(email: String, password: String, name: String): Member {
        val validEmail = Email.of(email)
        val validName = Member.validName(name)
        Member.requireValidPassword(password)
        return members.create(validEmail, validName, passwordEncoder.encode(password)!!)
    }

    /** 이메일이 없거나 비밀번호가 틀리면 구분 없이 null. BCrypt 비교 동안 DB 커넥션을 잡지 않도록 트랜잭션을 두지 않는다. */
    fun authenticate(email: String, password: String): Member? {
        // BCrypt 검증은 72바이트 초과분을 잘라 비교하므로, 가입 규칙을 넘는 입력은 비교 전에 거부한다.
        if (password.encodeToByteArray().size > Member.PASSWORD_MAX_BYTES) return null
        val member = runCatching { Email.of(email) }.getOrNull()?.let(members::findByEmail)
        val matched = passwordEncoder.matches(password, member?.passwordHash ?: dummyHash)
        return member?.takeIf { matched }
    }
}
