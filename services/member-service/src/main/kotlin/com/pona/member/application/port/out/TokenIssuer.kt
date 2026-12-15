package com.pona.member.application.port.out

import java.time.Duration

interface TokenIssuer {
    val accessTokenTtl: Duration

    fun issue(memberId: Long): String
}
