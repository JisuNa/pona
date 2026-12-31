package com.pona.order.infrastructure.client

import org.apache.hc.client5.http.config.ConnectionConfig
import org.apache.hc.client5.http.impl.classic.HttpClients
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder
import org.apache.hc.core5.util.Timeout
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory
import java.time.Duration

private const val MAX_CONNECTIONS = 50
private val CONNECT_TIMEOUT = Duration.ofSeconds(1)
private val READ_TIMEOUT = Duration.ofSeconds(3)

internal fun httpRequestFactory() = HttpComponentsClientHttpRequestFactory(
    HttpClients.custom()
        .setConnectionManager(
            PoolingHttpClientConnectionManagerBuilder.create()
                .setMaxConnPerRoute(MAX_CONNECTIONS)
                .setMaxConnTotal(MAX_CONNECTIONS)
                .setDefaultConnectionConfig(ConnectionConfig.custom().setConnectTimeout(Timeout.of(CONNECT_TIMEOUT)).build())
                .build(),
        )
        .disableAutomaticRetries()
        .build(),
).apply {
    setConnectionRequestTimeout(CONNECT_TIMEOUT)
    setReadTimeout(READ_TIMEOUT)
}
