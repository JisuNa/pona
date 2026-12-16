package com.pona.member.interfaces.web

import com.pona.member.application.MemberFacade
import com.pona.member.application.RefreshTokenService
import com.pona.member.application.port.out.TokenIssuer
import com.pona.member.interfaces.web.dto.LoginRequest
import com.pona.member.interfaces.web.dto.RefreshRequest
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
    private val refreshTokenService: RefreshTokenService,
) {
    @PostMapping("/members")
    fun signUp(@Valid @RequestBody request: SignUpRequest): NoDataResponse {
        memberFacade.signUp(request.email, request.password, request.name)
        return NoDataResponse()
    }

    @PostMapping("/auth/login")
    fun login(@Valid @RequestBody request: LoginRequest): SingleResponse<TokenResponse> {
        val member = memberFacade.authenticate(request.email, request.password)
        return tokens(member.id, refreshTokenService.issue(member.id))
    }

    @PostMapping("/auth/refresh")
    fun refresh(@Valid @RequestBody request: RefreshRequest): SingleResponse<TokenResponse> {
        val (memberId, refreshToken) = refreshTokenService.rotate(request.refreshToken)
        return tokens(memberId, refreshToken)
    }

    @GetMapping("/.well-known/jwks.json")
    fun jwks(): Map<String, Any> = tokenIssuer.jwkSet

    private fun tokens(memberId: Long, refreshToken: String) =
        SingleResponse(TokenResponse(tokenIssuer.issue(memberId), "Bearer", tokenIssuer.accessTokenTtl.toSeconds(), refreshToken))
}
