package com.pona.member.infrastructure.web

import com.pona.member.application.MemberService
import com.pona.member.infrastructure.security.JwtIssuer
import com.pona.member.infrastructure.web.dto.LoginRequest
import com.pona.member.infrastructure.web.dto.MemberResponse
import com.pona.member.infrastructure.web.dto.SignUpRequest
import com.pona.member.infrastructure.web.dto.TokenResponse
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
class MemberController(
    private val memberService: MemberService,
    private val jwtIssuer: JwtIssuer,
) {
    @PostMapping("/members")
    @ResponseStatus(HttpStatus.CREATED)
    fun signUp(@RequestBody request: SignUpRequest): MemberResponse =
        memberService.signUp(request.email, request.password, request.name)
            .let { MemberResponse(it.id, it.email.value, it.name) }

    @PostMapping("/auth/login")
    fun login(@RequestBody request: LoginRequest): TokenResponse {
        val member = memberService.authenticate(request.email, request.password)
        return TokenResponse(jwtIssuer.issue(member.id), "Bearer", jwtIssuer.accessTokenTtl.toSeconds())
    }

    @GetMapping("/.well-known/jwks.json")
    fun jwks(): Map<String, Any> = jwtIssuer.jwkSet
}
