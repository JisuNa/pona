package com.pona.member.interfaces.web.request

import com.pona.member.domain.model.Member
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

class MemberSignUpRequest(
    @field:NotBlank(message = "이메일을 입력해야 합니다")
    val email: String,
    @field:Size(min = Member.PASSWORD_MIN_LENGTH, message = "비밀번호는 {min}자 이상이어야 합니다")
    val password: String,
    @field:NotBlank(message = "이름을 입력해야 합니다")
    val name: String,
)
