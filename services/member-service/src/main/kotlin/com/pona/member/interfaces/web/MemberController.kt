package com.pona.member.interfaces.web

import com.pona.member.application.MemberFacade
import com.pona.member.application.port.out.TokenIssuer
import com.pona.member.interfaces.web.dto.LoginRequest
import com.pona.member.interfaces.web.dto.SignUpRequest
import com.pona.member.interfaces.web.dto.TokenResponse
import com.pona.member.interfaces.web.response.NoDataResponse
import com.pona.member.interfaces.web.response.SingleResponse
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

@RestController
class MemberController(
    private val memberFacade: MemberFacade,
    private val tokenIssuer: TokenIssuer,
) {
    @PostMapping("/members")
    fun signUp(@Valid @RequestBody request: SignUpRequest): NoDataResponse {
        memberFacade.signUp(request.email, request.password, request.name)
        return NoDataResponse()
    }

    @PostMapping("/auth/login")
    fun login(@Valid @RequestBody request: LoginRequest): SingleResponse<TokenResponse> {
        val member = memberFacade.authenticate(request.email, request.password)
        return SingleResponse(TokenResponse(tokenIssuer.issue(member.id), "Bearer", tokenIssuer.accessTokenTtl.toSeconds()))
    }

    @GetMapping("/.well-known/jwks.json")
    fun jwks(): Map<String, Any> = tokenIssuer.jwkSet
}
