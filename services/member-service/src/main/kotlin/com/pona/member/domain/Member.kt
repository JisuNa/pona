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
        const val PASSWORD_MAX_BYTES = 72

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
        private val FORMAT = Regex("""^[^@\s]+@[^@\s.]+(\.[^@\s.]+)+$""")

        fun of(raw: String): Email = raw.trim().lowercase().let {
            requireInput(it.length <= MAX_LENGTH && FORMAT.matches(it)) { "이메일 형식이 올바르지 않습니다" }
            Email(it)
        }
    }
}

class InvalidInputException(message: String) : RuntimeException(message)

private inline fun requireInput(valid: Boolean, message: () -> String) {
    if (!valid) throw InvalidInputException(message())
}

class DuplicateEmailException : RuntimeException("이미 가입된 이메일입니다")
