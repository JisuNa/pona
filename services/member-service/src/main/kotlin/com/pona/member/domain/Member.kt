package com.pona.member.domain

class Member(
    val id: Long,
    val email: Email,
    val name: String,
    val passwordHash: String,
) {
    companion object {
        const val NAME_MAX_LENGTH = 50
        const val PASSWORD_MIN_LENGTH = 8
        const val PASSWORD_MAX_BYTES = 72 // BCrypt 입력 한계

        fun validName(raw: String): String = raw.trim().also {
            requireInput(it.isNotEmpty() && it.length <= NAME_MAX_LENGTH) { "이름은 1~${NAME_MAX_LENGTH}자여야 합니다" }
        }

        fun requireValidPassword(raw: String) {
            requireInput(raw.length >= PASSWORD_MIN_LENGTH && raw.encodeToByteArray().size <= PASSWORD_MAX_BYTES) {
                "비밀번호는 ${PASSWORD_MIN_LENGTH}자 이상, UTF-8 ${PASSWORD_MAX_BYTES}바이트 이하여야 합니다"
            }
        }
    }
}

@JvmInline
value class Email private constructor(val value: String) {
    companion object {
        const val MAX_LENGTH = 255
        // 도메인은 점으로 구분된 비어 있지 않은 라벨 2개 이상 (빈 라벨, 끝의 점 거부)
        private val FORMAT = Regex("""^[^@\s]+@[^@\s.]+(\.[^@\s.]+)+$""")

        fun of(raw: String): Email = raw.trim().lowercase().let {
            requireInput(it.length <= MAX_LENGTH && FORMAT.matches(it)) { "이메일 형식이 올바르지 않습니다" }
            Email(it)
        }
    }
}

/** 사용자 입력 검증 실패. 메시지는 응답에 그대로 노출된다. */
class InvalidInputException(message: String) : RuntimeException(message)

private inline fun requireInput(valid: Boolean, message: () -> String) {
    if (!valid) throw InvalidInputException(message())
}

class DuplicateEmailException : RuntimeException("이미 가입된 이메일입니다")
