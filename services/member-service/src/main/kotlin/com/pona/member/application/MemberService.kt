package com.pona.member.application

import com.pona.member.application.exception.InvalidCredentialsException
import com.pona.member.application.port.out.MemberRepository
import com.pona.member.domain.Email
import com.pona.member.domain.Member
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate

@Service
class MemberService(
    private val members: MemberRepository,
    private val passwordEncoder: PasswordEncoder,
    transactionManager: PlatformTransactionManager,
) {
    private val readOnlyTx = TransactionTemplate(transactionManager).apply { isReadOnly = true }
    private val dummyHash = passwordEncoder.encode("timing-equalizer")

    @Transactional
    fun signUp(email: String, password: String, name: String): Member {
        val validEmail = Email.of(email)
        val validName = Member.validName(name)
        Member.requireValidPassword(password)
        return members.create(validEmail, validName, passwordEncoder.encode(password)!!)
    }

    fun authenticate(email: String, password: String): Member {
        if (password.encodeToByteArray().size > Member.PASSWORD_MAX_BYTES) throw InvalidCredentialsException()
        val member = runCatching { Email.of(email) }.getOrNull()?.let { readOnlyTx.execute { _ -> members.findByEmail(it) } }
        val matched = passwordEncoder.matches(password, member?.passwordHash ?: dummyHash)
        return member?.takeIf { matched } ?: throw InvalidCredentialsException()
    }
}
