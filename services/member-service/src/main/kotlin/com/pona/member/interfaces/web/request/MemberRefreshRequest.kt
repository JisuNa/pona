package com.pona.member.interfaces.web.request

import jakarta.validation.constraints.NotBlank

class MemberRefreshRequest(
    @field:NotBlank(message = "리프레시 토큰을 입력해야 합니다")
    val refreshToken: String,
)
