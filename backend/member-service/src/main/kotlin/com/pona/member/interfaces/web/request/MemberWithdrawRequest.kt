package com.pona.member.interfaces.web.request

import jakarta.validation.constraints.NotBlank

class MemberWithdrawRequest(
    @field:NotBlank(message = "비밀번호를 입력해야 합니다")
    val password: String,
)
