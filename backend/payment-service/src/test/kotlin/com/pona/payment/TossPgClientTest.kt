package com.pona.payment

import com.pona.payment.infrastructure.client.TossPgClient
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder
import org.springframework.boot.http.client.HttpClientSettings
import org.springframework.web.client.RestClient
import java.time.Duration

class TossPgClientTest {
    @ParameterizedTest
    @ValueSource(strings = ["", " "])
    fun `시크릿 키가 비어 있으면 만들 수 없다`(secretKey: String) {
        assertThrows(IllegalArgumentException::class.java) {
            TossPgClient(
                RestClient.builder(),
                ClientHttpRequestFactoryBuilder.detect(),
                HttpClientSettings.defaults(),
                "http://localhost",
                secretKey,
                Duration.ofSeconds(1),
            )
        }
    }
}
