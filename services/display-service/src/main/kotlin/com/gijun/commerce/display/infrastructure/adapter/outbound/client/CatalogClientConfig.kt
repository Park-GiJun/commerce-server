package com.gijun.commerce.display.infrastructure.adapter.outbound.client

import com.gijun.commerce.display.application.port.outbound.client.CatalogProductClientPort
import feign.RequestInterceptor
import org.springframework.cloud.openfeign.EnableFeignClients
import org.springframework.cloud.openfeign.clientconfig.HttpClient5FeignConfiguration.HttpClientBuilderCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration(proxyBeanMethods = false)
@EnableFeignClients(clients = [CatalogProductHttpClient::class])
class CatalogClientConfig {
    @Bean
    fun catalogProductClientPort(http: CatalogProductHttpClient): CatalogProductClientPort = CatalogProductClientAdapter(http)

    @Bean
    fun apiVersionInterceptor(): RequestInterceptor = RequestInterceptor { it.header(API_VERSION_HEADER, API_VERSION) }

    @Bean
    fun noAutomaticRetries(): HttpClientBuilderCustomizer = HttpClientBuilderCustomizer { it.disableAutomaticRetries() }

    private companion object {
        const val API_VERSION_HEADER = "X-API-Version"
        const val API_VERSION = "1"
    }
}
