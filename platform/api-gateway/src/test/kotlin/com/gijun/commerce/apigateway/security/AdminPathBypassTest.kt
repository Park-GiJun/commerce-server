package com.gijun.commerce.apigateway.security

import com.gijun.commerce.apigateway.support.Downstream
import com.gijun.commerce.apigateway.support.GATEWAY_CONFIG
import com.gijun.commerce.apigateway.support.GatewayRoutes
import com.gijun.commerce.apigateway.support.TestTokens
import com.gijun.commerce.apigateway.support.rawRequest
import io.kotest.assertions.withClue
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.extensions.spring.SpringExtension
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldBeIn
import io.kotest.matchers.shouldBe
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.core.env.Environment
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource

@DisplayName("관리자 경로를 돌아가는 주소와 gateway 자신의 경로")
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = [
        "spring.config.import=file:$GATEWAY_CONFIG",
        "spring.cloud.discovery.enabled=true",
        "management.endpoints.web.exposure.include=health,info,prometheus",
    ],
)
class AdminPathBypassTest : FunSpec() {
    @Autowired
    lateinit var environment: Environment

    init {
        extension(SpringExtension())

        val port by lazy { environment.getRequiredProperty("local.server.port").toInt() }

        beforeTest { downstream.reset() }

        test("ADMIN 이 아니면 관리자 경로를 어떤 모양으로 적어도 서비스에 닿지 않는다") {
            (DISGUISED + ABSOLUTE.replace("PORT", port.toString())).forEach { target ->
                listOf("GET", "HEAD", "POST").forEach { method ->
                    withClue("$method $target") {
                        rawRequest(port, method, target, bearer("USER")).status shouldBeIn listOf(400, 403, 404)
                        rawRequest(port, method, target).status shouldBeIn listOf(400, 401)

                        downstream.received.shouldBeEmpty()
                    }
                }
            }
        }

        test("같은 주소를 관리자가 바르게 적으면 GET · HEAD · 끝 슬래시 모두 넘어간다") {
            listOf("GET /api/admin/products", "HEAD /api/admin/products", "GET /api/admin/products/").forEach { line ->
                downstream.reset()

                rawRequest(port, line.substringBefore(" "), line.substringAfter(" "), bearer("USER ADMIN")).status shouldBe 200

                downstream.received.single().line shouldBe line
            }
        }

        test("공개 조회의 HEAD 와 공개 경로의 쓰기는 토큰이 없으면 401 이다") {
            listOf("HEAD" to "/api/products/P0001", "HEAD" to "/api/categories", "POST" to "/api/products", "GET" to "/api/auth/login")
                .forEach { (method, target) ->
                    withClue("$method $target") { rawRequest(port, method, target).status shouldBe 401 }
                }

            downstream.received.shouldBeEmpty()
        }

        test("없는 경로는 토큰이 있으면 404, 없으면 401 이다") {
            rawRequest(port, "GET", "/nowhere", bearer("USER")).status shouldBe 404
            rawRequest(port, "GET", "/nowhere").status shouldBe 401
        }

        test("토큰 없이 열리는 gateway 자신의 경로는 health 와 prometheus 뿐이다") {
            listOf("/actuator/health", "/actuator/prometheus").forEach { rawRequest(port, "GET", it).status shouldBe 200 }
            listOf("/actuator", "/actuator/info", "/error", "/.well-known/oauth-protected-resource").forEach {
                withClue(it) { rawRequest(port, "GET", it).status shouldBe 401 }
            }
        }

        test("세션을 만들지 않는다") {
            rawRequest(port, "GET", "/api/orders", bearer("USER")).headerValues("Set-Cookie").shouldBeEmpty()
            rawRequest(port, "GET", "/api/orders").headerValues("Set-Cookie").shouldBeEmpty()
        }
    }

    companion object {
        private const val ABSOLUTE = "http://localhost:PORT/api/admin/products"
        private val DISGUISED =
            listOf(
                "/api/admin",
                "/api/admin/",
                "/api/admin/products",
                "/api/admin/products/",
                "/api/admin/products.json",
                "//api/admin/products",
                "/api//admin/products",
                "/api/admin//products",
                "/api/admin;x=1/products",
                "/api;x=1/admin/products",
                "/api/admin/products;x=1",
                "/api/%61dmin/products",
                "/%61pi/admin/products",
                "/api/%2561dmin/products",
                "/api%2Fadmin/products",
                "/api/admin%2Fproducts",
                "/api%5Cadmin/products",
                "/api/admin\\products",
                "/api/products/../admin/products",
                "/api/products/%2e%2e/admin/products",
                "/api/products/..;/admin/products",
                "/api/./admin/products",
                "/api/ADMIN/products",
                "/API/admin/products",
                "/api/admin/products%00",
                "/api/admin%20/products",
            )

        private val downstream = Downstream()

        private fun bearer(scope: String): List<Pair<String, String>> =
            listOf("Authorization" to "Bearer ${TestTokens.token(subject = "user-1", scope = scope)}")

        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) = GatewayRoutes.register(registry, downstream)
    }
}
