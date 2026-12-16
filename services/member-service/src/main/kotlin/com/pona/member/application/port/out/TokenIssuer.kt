package com.pona.member.application.port.out

import java.time.Duration

interface TokenIssuer {
    val accessTokenTtl: Duration

    val jwkSet: Map<String, Any>

    fun issue(memberId: Long): String

    fun issueRefresh(memberId: Long): String

    fun verifyRefresh(token: String): Long
}
