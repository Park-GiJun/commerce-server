package com.gijun.commerce.display.infrastructure.adapter.inbound.web

import com.gijun.commerce.shared.web.GlobalExceptionHandler
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.client.RestTestClient
import org.springframework.web.accept.ApiVersionResolver
import org.springframework.web.accept.ApiVersionStrategy
import org.springframework.web.accept.DefaultApiVersionStrategy
import org.springframework.web.accept.SemanticApiVersionParser

object WebFixtures {
    fun client(controller: Any): RestTestClient =
        RestTestClient
            .bindToController(controller)
            .configureServer<RestTestClient.StandaloneSetupBuilder> {
                it.setControllerAdvice(GlobalExceptionHandler()).setApiVersionStrategy(apiVersions())
            }.build()

    private fun apiVersions(): ApiVersionStrategy =
        DefaultApiVersionStrategy(
            listOf(ApiVersionResolver { it.getHeader("X-API-Version") }),
            SemanticApiVersionParser(),
            null,
            "1",
            true,
            null,
            null,
        ).apply { addSupportedVersion("1") }

    fun RestTestClient.postJson(
        uri: String,
        body: String?,
        userId: String?,
    ): RestTestClient.ResponseSpec =
        post()
            .uri(uri)
            .apply { userId?.let { header("X-User-Id", it) } }
            .apply { body?.let { contentType(MediaType.APPLICATION_JSON).body(it) } }
            .exchange()

    fun RestTestClient.ResponseSpec.expectError(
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
