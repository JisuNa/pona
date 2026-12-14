package com.pona.member.domain.model

import com.pona.member.domain.exception.requireInput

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
