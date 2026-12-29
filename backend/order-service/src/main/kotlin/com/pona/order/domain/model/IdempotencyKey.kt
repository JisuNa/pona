package com.pona.order.domain.model

import com.pona.order.domain.exception.requireInput
import java.util.UUID

@JvmInline
value class IdempotencyKey private constructor(val value: UUID) {
    companion object {
        private val FORMAT = Regex("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}")

        fun of(raw: String): IdempotencyKey {
            requireInput(FORMAT.matches(raw), "Idempotency-Key는 UUID 형식이어야 합니다")
            return IdempotencyKey(UUID.fromString(raw))
        }
    }
}
