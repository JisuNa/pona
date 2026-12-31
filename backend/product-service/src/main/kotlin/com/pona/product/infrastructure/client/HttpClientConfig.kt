package com.pona.product.infrastructure.client

import org.apache.hc.core5.util.Timeout
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.http.client.HttpComponentsClientHttpRequestFactoryBuilder
import org.springframework.boot.http.client.autoconfigure.ClientHttpRequestFactoryBuilderCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Duration

@Configuration
class HttpClientConfig {
    @Bean
    fun httpClientCustomizer(
        @Value("\${http-client.max-connections}") maxConnections: Int,
        @Value("\${http-client.connection-request-timeout}") connectionRequestTimeout: Duration,
    ) = ClientHttpRequestFactoryBuilderCustomizer<HttpComponentsClientHttpRequestFactoryBuilder> { builder ->
        builder
            .withHttpClientCustomizer { it.disableAutomaticRetries() }
            .withConnectionManagerCustomizer { it.setMaxConnPerRoute(maxConnections).setMaxConnTotal(maxConnections) }
            .withDefaultRequestConfigCustomizer { it.setConnectionRequestTimeout(Timeout.of(connectionRequestTimeout)) }
    }
}
