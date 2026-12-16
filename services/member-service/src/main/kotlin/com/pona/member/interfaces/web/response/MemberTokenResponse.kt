package com.pona.member.interfaces.web.response

import com.fasterxml.jackson.annotation.JsonInclude

@JsonInclude(JsonInclude.Include.NON_NULL)
class MemberTokenResponse(val accessToken: String, val tokenType: String, val expiresIn: Long, val refreshToken: String?)
