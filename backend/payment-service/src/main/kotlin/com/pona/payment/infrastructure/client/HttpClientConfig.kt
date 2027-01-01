package com.pona.payment.infrastructure.client

import org.apache.hc.core5.util.Timeout
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.http.client.HttpComponentsClientHttpRequestFactoryBuilder
import org.springframework.boot.http.client.autoconfigure.ClientHttpRequestFactoryBuilderCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(HttpClientProperties::class)
class HttpClientConfig {
    @Bean
    fun httpClientCustomizer(
        httpClientProperties: HttpClientProperties,
    ): ClientHttpRequestFactoryBuilderCustomizer<HttpComponentsClientHttpRequestFactoryBuilder> =
        ClientHttpRequestFactoryBuilderCustomizer { builder ->
            builder
                .withHttpClientCustomizer { it.disableAutomaticRetries() }
                .withConnectionManagerCustomizer {
                    it.setMaxConnPerRoute(httpClientProperties.maxConnections)
                        .setMaxConnTotal(httpClientProperties.maxConnections)
                }
                .withDefaultRequestConfigCustomizer {
                    it.setConnectionRequestTimeout(Timeout.of(httpClientProperties.connectionRequestTimeout))
                }
        }
}
