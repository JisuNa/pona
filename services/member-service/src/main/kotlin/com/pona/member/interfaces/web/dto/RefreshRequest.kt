package com.pona.member.interfaces.web.dto

import jakarta.validation.constraints.NotBlank

class RefreshRequest(
    @field:NotBlank(message = "리프레시 토큰을 입력해야 합니다")
    val refreshToken: String,
)
