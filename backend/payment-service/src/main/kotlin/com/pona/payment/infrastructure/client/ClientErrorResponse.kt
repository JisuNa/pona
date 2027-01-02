package com.pona.payment.infrastructure.client

import org.springframework.web.client.RestClientException
import org.springframework.web.client.RestClientResponseException

data class ClientErrorResponse(
    val code: String?,
)

fun RestClientResponseException.errorCode(): String? = try {
    getResponseBodyAs(ClientErrorResponse::class.java)?.code
} catch (_: RestClientException) {
    null
}
