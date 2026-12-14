package com.pona.member.infrastructure.web.dto

class TokenResponse(val accessToken: String, val tokenType: String, val expiresIn: Long)
