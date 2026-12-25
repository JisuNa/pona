package com.pona.member.interfaces.web.response

import java.time.Instant

class MemberResponse(val id: Long, val email: String, val name: String, val createdAt: Instant)
