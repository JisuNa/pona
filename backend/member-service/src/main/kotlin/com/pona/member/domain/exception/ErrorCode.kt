package com.pona.member.domain.exception

enum class ErrorCode(
    val message: String,
) {
    INVALID_INPUT("입력값이 올바르지 않습니다"),
    DUPLICATE_EMAIL("이미 가입된 이메일입니다"),
    INVALID_CREDENTIALS("이메일 또는 비밀번호가 올바르지 않습니다"),
    INVALID_REFRESH_TOKEN("리프레시 토큰이 유효하지 않습니다"),
    UNAUTHORIZED("인증이 필요합니다"),
    MEMBER_NOT_FOUND("회원을 찾을 수 없습니다"),
    PASSWORD_MISMATCH("비밀번호가 일치하지 않습니다"),
}
