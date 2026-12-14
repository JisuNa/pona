package com.pona.member.interfaces.web

import com.pona.member.application.MemberFacade
import com.pona.member.application.port.out.TokenIssuer
import com.pona.member.interfaces.web.dto.LoginRequest
import com.pona.member.interfaces.web.dto.MemberResponse
import com.pona.member.interfaces.web.dto.SignUpRequest
import com.pona.member.interfaces.web.dto.TokenResponse
import com.pona.member.interfaces.web.response.SingleResponse
import com.pona.member.interfaces.web.response.SuccessCode
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
class MemberController(
    private val memberFacade: MemberFacade,
    private val tokenIssuer: TokenIssuer,
) {
    @PostMapping("/members")
    @ResponseStatus(HttpStatus.CREATED)
    fun signUp(@RequestBody request: SignUpRequest): SingleResponse<MemberResponse> =
        memberFacade.signUp(request.email, request.password, request.name)
            .let { SingleResponse(MemberResponse(it.id, it.email.value, it.name), SuccessCode.CREATED) }

    @PostMapping("/auth/login")
    fun login(@RequestBody request: LoginRequest): SingleResponse<TokenResponse> {
        val member = memberFacade.authenticate(request.email, request.password)
        return SingleResponse(TokenResponse(tokenIssuer.issue(member.id), "Bearer", tokenIssuer.accessTokenTtl.toSeconds()))
    }

    @GetMapping("/.well-known/jwks.json")
    fun jwks(): Map<String, Any> = tokenIssuer.jwkSet
}
