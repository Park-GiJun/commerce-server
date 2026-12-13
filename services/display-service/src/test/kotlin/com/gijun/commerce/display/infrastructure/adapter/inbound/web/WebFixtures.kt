package com.gijun.commerce.display.infrastructure.adapter.inbound.web

import com.gijun.commerce.shared.web.GlobalExceptionHandler
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient

object WebFixtures {
    fun client(controller: Any): WebTestClient =
        WebTestClient
            .bindToController(controller)
            .controllerAdvice(GlobalExceptionHandler())
            .apiVersioning { it.useRequestHeader("X-API-Version").setDefaultVersion("1").addSupportedVersions("1") }
            .build()

    fun WebTestClient.postJson(
        uri: String,
        body: String?,
        userId: String?,
    ): WebTestClient.ResponseSpec =
        post()
            .uri(uri)
            .apply { userId?.let { header("X-User-Id", it) } }
            .apply { body?.let { contentType(MediaType.APPLICATION_JSON).bodyValue(it) } }
            .exchange()

    fun WebTestClient.ResponseSpec.expectError(
        status: Int,
        code: String,
    ) {
        expectStatus()
            .isEqualTo(status)
            .expectBody()
            .jsonPath("$.error.code")
            .isEqualTo(code)
            .jsonPath("$.data")
            .doesNotExist()
    }
}
