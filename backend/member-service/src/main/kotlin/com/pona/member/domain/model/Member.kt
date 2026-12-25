package com.pona.member.domain.model

import com.pona.member.domain.exception.requireInput
import java.time.Instant

class Member(
    val id: Long,
    val email: Email,
    val name: String,
    val passwordHash: String,
    val createdAt: Instant,
) {
    companion object {
        const val NAME_MAX_LENGTH = 50
        const val PASSWORD_MIN_LENGTH = 8
        const val PASSWORD_MAX_BYTES = 72

        fun validName(raw: String): String = raw.trim().also {
            requireInput(it.codePoints().anyMatch(Character::isLetterOrDigit) && it.length <= NAME_MAX_LENGTH) { "이름은 글자나 숫자를 포함해 1~${NAME_MAX_LENGTH}자여야 합니다" }
        }

        fun requireValidPassword(raw: String) {
            requireInput(raw.isNotBlank()) { "비밀번호를 입력해야 합니다" }
            requireInput(raw.length >= PASSWORD_MIN_LENGTH && raw.encodeToByteArray().size <= PASSWORD_MAX_BYTES) {
                "비밀번호는 ${PASSWORD_MIN_LENGTH}자 이상, UTF-8 ${PASSWORD_MAX_BYTES}바이트 이하여야 합니다"
            }
        }
    }
}
