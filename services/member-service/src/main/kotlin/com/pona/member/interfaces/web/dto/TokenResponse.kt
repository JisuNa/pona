package com.pona.member.interfaces.web.dto

class TokenResponse(val accessToken: String, val tokenType: String, val expiresIn: Long, val refreshToken: String)
