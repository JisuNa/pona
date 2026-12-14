package com.pona.member.domain.exception

enum class ErrorCode(
    val code: String,
    val message: String,
) {
    INVALID_INPUT("MEMBER_001", "입력값이 올바르지 않습니다"),
    DUPLICATE_EMAIL("MEMBER_002", "이미 가입된 이메일입니다"),
    INVALID_CREDENTIALS("AUTH_001", "이메일 또는 비밀번호가 올바르지 않습니다"),
}
