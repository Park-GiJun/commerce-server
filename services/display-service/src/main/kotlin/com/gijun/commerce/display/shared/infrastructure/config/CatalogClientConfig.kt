package com.gijun.commerce.display.shared.infrastructure.config

import com.gijun.commerce.display.application.port.outbound.client.CatalogProductClientPort
import com.gijun.commerce.display.infrastructure.adapter.outbound.client.CatalogProductClientAdapter
import com.gijun.commerce.display.infrastructure.adapter.outbound.client.CatalogProductHttpClient
import io.micrometer.observation.ObservationRegistry
import io.netty.channel.ChannelOption
import java.time.Duration
import org.springframework.beans.factory.ObjectProvider
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.cloud.client.loadbalancer.reactive.ReactorLoadBalancerExchangeFilterFunction
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.client.reactive.ReactorClientHttpConnector
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.support.WebClientAdapter
import org.springframework.web.service.invoker.HttpServiceProxyFactory
import reactor.netty.http.client.HttpClient

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(DisplayProperties::class)
class CatalogClientConfig {
    @Bean
    fun catalogProductClientPort(
        loadBalancer: ReactorLoadBalancerExchangeFilterFunction,
        observations: ObjectProvider<ObservationRegistry>,
        properties: DisplayProperties,
    ): CatalogProductClientPort {
        val builder = WebClient.builder().filter(loadBalancer)
        observations.ifAvailable { builder.observationRegistry(it) }
        return CatalogProductClientAdapter(catalogProductHttpClient(builder, CATALOG_BASE_URL, properties.catalogClientTimeout))
    }

    companion object {
        const val CATALOG_BASE_URL = "http://catalog-service"
        private const val API_VERSION_HEADER = "X-API-Version"
        private const val API_VERSION = "1"

        fun catalogProductHttpClient(
            builder: WebClient.Builder,
            baseUrl: String,
            timeout: Duration,
        ): CatalogProductHttpClient {
            val http =
                HttpClient
                    .create()
                    .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, timeout.toMillis().toInt())
                    .responseTimeout(timeout)
            val client =
                builder
                    .baseUrl(baseUrl)
                    .defaultHeader(API_VERSION_HEADER, API_VERSION)
                    .clientConnector(ReactorClientHttpConnector(http))
                    .build()
            return HttpServiceProxyFactory
                .builderFor(WebClientAdapter.create(client))
                .build()
                .createClient(CatalogProductHttpClient::class.java)
        }
    }
}
