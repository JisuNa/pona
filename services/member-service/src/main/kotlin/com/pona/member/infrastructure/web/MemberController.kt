package com.pona.member.infrastructure.web

import com.pona.member.application.MemberService
import com.pona.member.domain.DuplicateEmailException
import com.pona.member.domain.InvalidInputException
import com.pona.member.infrastructure.security.JwtIssuer
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException

@RestController
class MemberController(
    private val memberService: MemberService,
    private val jwtIssuer: JwtIssuer,
) {
    // 비밀번호·토큰을 담는 DTO 는 toString() 으로 노출되지 않도록 data class 로 두지 않는다.
    class SignUpRequest(val email: String, val password: String, val name: String)
    class LoginRequest(val email: String, val password: String)
    data class MemberResponse(val id: Long, val email: String, val name: String)
    class TokenResponse(val accessToken: String, val tokenType: String, val expiresIn: Long)

    @PostMapping("/members")
    @ResponseStatus(HttpStatus.CREATED)
    fun signUp(@RequestBody request: SignUpRequest): MemberResponse =
        memberService.signUp(request.email, request.password, request.name)
            .let { MemberResponse(it.id, it.email.value, it.name) }

    @PostMapping("/auth/login")
    fun login(@RequestBody request: LoginRequest): TokenResponse {
        val member = memberService.authenticate(request.email, request.password)
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다")
        return TokenResponse(jwtIssuer.issue(member.id), "Bearer", jwtIssuer.accessTokenTtl.toSeconds())
    }

    @GetMapping("/.well-known/jwks.json")
    fun jwks(): Map<String, Any> = jwtIssuer.jwkSet

    @ExceptionHandler
    fun invalidInput(e: InvalidInputException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.message)

    @ExceptionHandler
    fun duplicateEmail(e: DuplicateEmailException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.message)
}
