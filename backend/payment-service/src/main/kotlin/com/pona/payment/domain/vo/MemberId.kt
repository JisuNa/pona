package com.pona.payment.domain.vo

import com.pona.payment.domain.exception.requireInput

@JvmInline
value class MemberId(val value: Long) {
    init {
        requireInput(value >= 1, "회원 ID는 1 이상이어야 합니다")
    }
}
