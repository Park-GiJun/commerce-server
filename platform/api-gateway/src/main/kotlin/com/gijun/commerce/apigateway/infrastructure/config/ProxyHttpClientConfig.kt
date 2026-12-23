package com.gijun.commerce.apigateway.infrastructure.config

import org.apache.hc.core5.util.TimeValue
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder
import org.springframework.boot.http.client.HttpComponentsClientHttpRequestFactoryBuilder
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class ProxyHttpClientConfig {
    @Bean
    fun proxyRequestFactoryBuilder(): HttpComponentsClientHttpRequestFactoryBuilder =
        ClientHttpRequestFactoryBuilder
            .httpComponents()
            .withHttpClientCustomizer { client ->
                client
                    .disableAutomaticRetries()
                    .disableCookieManagement()
                    .disableContentCompression()
                    .disableDefaultUserAgent()
                    .setKeepAliveStrategy { _, _ -> IDLE_CONNECTION_LIFETIME }
            }.withConnectionManagerCustomizer { connections ->
                connections
                    .setMaxConnPerRoute(MAX_CONNECTIONS)
                    .setMaxConnTotal(MAX_CONNECTIONS)
            }

    private companion object {
        const val MAX_CONNECTIONS = 8192
        val IDLE_CONNECTION_LIFETIME: TimeValue = TimeValue.ofSeconds(30)
    }
}
