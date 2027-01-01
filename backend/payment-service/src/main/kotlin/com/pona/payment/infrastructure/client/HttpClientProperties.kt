package com.pona.payment.infrastructure.client

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties("http-client")
data class HttpClientProperties(
    val maxConnections: Int,
    val connectionRequestTimeout: Duration,
)
