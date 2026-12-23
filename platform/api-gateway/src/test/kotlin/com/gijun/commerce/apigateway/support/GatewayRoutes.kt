package com.gijun.commerce.apigateway.support

import org.springframework.boot.env.YamlPropertySourceLoader
import org.springframework.core.env.EnumerablePropertySource
import org.springframework.core.io.FileSystemResource
import org.springframework.test.context.DynamicPropertyRegistry

internal const val GATEWAY_CONFIG = "../config-server/src/main/resources/config-repo/api-gateway.yml"

internal object GatewayRoutes {
    private val values: List<String> =
        YamlPropertySourceLoader()
            .load("api-gateway", FileSystemResource(GATEWAY_CONFIG))
            .filterIsInstance<EnumerablePropertySource<*>>()
            .flatMap { source -> source.propertyNames.filter { "webmvc.routes[" in it }.map { source.getProperty(it).toString() } }

    val services: List<String> = values.filter { it.startsWith("lb://") }.map { it.removePrefix("lb://") }.distinct()

    val paths: List<String> = values.filter { it.startsWith("Path=") }.flatMap { it.removePrefix("Path=").split(",") }

    fun register(
        registry: DynamicPropertyRegistry,
        downstream: Downstream,
    ) {
        registry.add("commerce.jwt.public-key") { TestTokens.publicKeyPem() }
        services.forEach { service ->
            registry.add("spring.cloud.discovery.client.simple.instances.$service[0].uri") { downstream.uri }
        }
    }
}
