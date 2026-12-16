package com.pona.member.interfaces.web.dto

import com.fasterxml.jackson.annotation.JsonInclude

@JsonInclude(JsonInclude.Include.NON_NULL)
class TokenResponse(val accessToken: String, val tokenType: String, val expiresIn: Long, val refreshToken: String?)
