package com.pona.payment.infrastructure.client

import com.pona.payment.application.port.out.PgClient
import com.pona.payment.domain.model.Payment
import com.pona.payment.domain.model.PaymentConfirmResult
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder
import org.springframework.boot.http.client.HttpClientSettings
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import org.springframework.web.client.RestClientResponseException
import org.springframework.web.client.toEntity
import java.time.Duration

@Component
class TossPgClient(
    restClientBuilder: RestClient.Builder,
    clientHttpRequestFactoryBuilder: ClientHttpRequestFactoryBuilder<*>,
    httpClientSettings: HttpClientSettings,
    @Value("\${toss.url}") url: String,
    @Value("\${toss.secret-key}") secretKey: String,
    @Value("\${toss.read-timeout}") readTimeout: Duration,
) : PgClient {
    init {
        require(secretKey.isNotBlank()) { "TOSS_SECRET_KEY 값이 비어 있습니다" }
    }

    private val restClient = restClientBuilder
        .requestFactory(clientHttpRequestFactoryBuilder.build(httpClientSettings.withReadTimeout(readTimeout)))
        .baseUrl(url)
        .defaultHeaders { it.setBasicAuth(secretKey, "") }
        .build()

    override fun confirmPayment(payment: Payment): PaymentConfirmResult = try {
        val pgOrderId = payment.pgOrderId.toString()
        val response = restClient.post().uri(CONFIRM_PATH)
            .header(IDEMPOTENCY_KEY_HEADER, pgOrderId)
            .contentType(MediaType.APPLICATION_JSON)
            .body(TossConfirmRequest(checkNotNull(payment.pgPaymentKey), pgOrderId, payment.amount))
            .retrieve().toEntity<TossPaymentResponse>()
        val approved = if (response.statusCode == HttpStatus.OK) response.body?.toApproved(payment) else null
        approved ?: unknown(payment, "${response.statusCode}, 승인 응답이 저장한 결제와 일치하지 않습니다")
    } catch (e: RestClientResponseException) {
        val code = e.errorCode()
        if (e.statusCode.is4xxClientError && code in REJECTION_CODES) {
            PaymentConfirmResult.Rejected(checkNotNull(code))
        } else {
            unknown(payment, "${e.statusCode}, $code")
        }
    } catch (e: RestClientException) {
        unknown(payment, e.mostSpecificCause.javaClass.simpleName)
    }

    private fun unknown(payment: Payment, reason: String): PaymentConfirmResult {
        log.error("토스 승인 결과를 확인하지 못했습니다. 주문 ID: {}, 결제 ID: {}, 원인: {}", payment.orderId, payment.id, reason)
        return PaymentConfirmResult.Unknown
    }

    private companion object {
        const val CONFIRM_PATH = "/v1/payments/confirm"
        const val IDEMPOTENCY_KEY_HEADER = "Idempotency-Key"
        val REJECTION_CODES = setOf(
            "REJECT_CARD_COMPANY",
            "REJECT_CARD_PAYMENT",
            "REJECT_ACCOUNT_PAYMENT",
            "REJECT_TOSSPAY_INVALID_ACCOUNT",
            "INVALID_REJECT_CARD",
            "FDS_ERROR",
            "INVALID_CARD_EXPIRATION",
            "INVALID_STOPPED_CARD",
            "INVALID_CARD_LOST_OR_STOLEN",
            "INVALID_CARD_NUMBER",
            "INVALID_ACCOUNT_INFO_RE_REGISTER",
            "RESTRICTED_TRANSFER_ACCOUNT",
            "INVALID_PASSWORD",
            "EXCEED_MAX_DAILY_PAYMENT_COUNT",
            "EXCEED_MAX_PAYMENT_AMOUNT",
            "EXCEED_MAX_AMOUNT",
            "EXCEED_MAX_MONTHLY_PAYMENT_AMOUNT",
            "EXCEED_MAX_ONE_DAY_AMOUNT",
            "EXCEED_MAX_ONE_DAY_WITHDRAW_AMOUNT",
            "EXCEED_MAX_ONE_TIME_WITHDRAW_AMOUNT",
            "EXCEED_MAX_AUTH_COUNT",
            "BELOW_MINIMUM_AMOUNT",
            "EXCEED_MAX_CARD_INSTALLMENT_PLAN",
            "INVALID_CARD_INSTALLMENT_PLAN",
            "NOT_SUPPORTED_INSTALLMENT_PLAN_CARD_OR_MERCHANT",
            "NOT_SUPPORTED_MONTHLY_INSTALLMENT_PLAN",
            "NOT_ALLOWED_POINT_USE",
            "NOT_AVAILABLE_PAYMENT",
            "NOT_AVAILABLE_BANK",
            "NOT_FOUND_PAYMENT_SESSION",
            "NOT_FOUND_PAYMENT",
        )
        val log = LoggerFactory.getLogger(TossPgClient::class.java)
    }
}
