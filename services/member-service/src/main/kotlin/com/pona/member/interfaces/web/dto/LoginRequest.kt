package com.pona.member.interfaces.web.dto

import jakarta.validation.constraints.NotBlank

class LoginRequest(
    @field:NotBlank(message = "이메일을 입력해야 합니다")
    val email: String,
    @field:NotBlank(message = "비밀번호를 입력해야 합니다")
    val password: String,
)
