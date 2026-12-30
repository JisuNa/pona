package com.pona.member.interfaces.web

import com.pona.member.application.MemberFacade
import com.pona.member.application.port.out.TokenIssuer
import com.pona.member.interfaces.web.request.MemberLoginRequest
import com.pona.member.interfaces.web.request.MemberRefreshRequest
import com.pona.member.interfaces.web.request.MemberSignUpRequest
import com.pona.member.interfaces.web.request.MemberWithdrawRequest
import com.pona.member.interfaces.web.response.MemberResponse
import com.pona.member.interfaces.web.response.MemberTokenResponse
import com.pona.member.interfaces.web.response.common.NoDataResponse
import com.pona.member.interfaces.web.response.common.SingleResponse
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RestController

@RestController
class MemberController(
    private val memberFacade: MemberFacade,
    private val tokenIssuer: TokenIssuer,
) {
    @PostMapping("/members")
    fun signUp(@Valid @RequestBody request: MemberSignUpRequest): NoDataResponse {
        memberFacade.signUp(request.email, request.password, request.name)
        return NoDataResponse()
    }

    @PostMapping("/auth/login")
    fun login(@Valid @RequestBody request: MemberLoginRequest): SingleResponse<MemberTokenResponse> {
        val member = memberFacade.authenticate(request.email, request.password)
        return tokens(member.id, tokenIssuer.issueRefresh(member.id))
    }

    @PostMapping("/auth/refresh")
    fun refresh(@Valid @RequestBody request: MemberRefreshRequest): SingleResponse<MemberTokenResponse> {
        val member = memberFacade.getMemberForRefresh(tokenIssuer.verifyRefresh(request.refreshToken))
        return tokens(member.id, null)
    }

    @GetMapping("/members/me")
    fun getMember(@RequestHeader(MEMBER_ID_HEADER) memberId: Long): SingleResponse<MemberResponse> {
        val member = memberFacade.getMember(memberId)
        return SingleResponse(MemberResponse(member.id, member.email.value, member.name, member.createdAt))
    }

    @PostMapping("/members/me/withdraw")
    fun withdraw(@RequestHeader(MEMBER_ID_HEADER) memberId: Long, @Valid @RequestBody request: MemberWithdrawRequest): NoDataResponse {
        memberFacade.withdraw(memberId, request.password)
        return NoDataResponse()
    }

    private fun tokens(memberId: Long, refreshToken: String?) =
        SingleResponse(MemberTokenResponse(tokenIssuer.issue(memberId), "Bearer", tokenIssuer.accessTokenTtl.toSeconds(), refreshToken))

    private companion object {
        const val MEMBER_ID_HEADER = "X-Member-Id"
    }
}
