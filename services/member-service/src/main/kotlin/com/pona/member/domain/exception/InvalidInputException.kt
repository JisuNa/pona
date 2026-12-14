package com.pona.member.domain.exception

class InvalidInputException(message: String) : RuntimeException(message)

internal inline fun requireInput(valid: Boolean, message: () -> String) {
    if (!valid) throw InvalidInputException(message())
}
