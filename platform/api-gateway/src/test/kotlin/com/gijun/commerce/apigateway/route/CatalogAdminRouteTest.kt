package com.gijun.commerce.apigateway.route

import com.gijun.commerce.apigateway.support.Downstream
import com.gijun.commerce.apigateway.support.TestTokens
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.extensions.spring.SpringExtension
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.core.env.Environment
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.client.RestTestClient

@DisplayName("gateway 의 catalog 관리자 라우트")
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = [
        "spring.config.import=file:../config-server/src/main/resources/config-repo/api-gateway.yml",
        "spring.cloud.discovery.enabled=true",
    ],
)
class CatalogAdminRouteTest : FunSpec() {
    @Autowired
    lateinit var environment: Environment

    init {
        extension(SpringExtension())

        val client by lazy {
            RestTestClient
                .bindToServer()
                .baseUrl("http://localhost:${environment.getProperty("local.server.port")}")
                .build()
        }

        fun call(
            method: String,
            uri: String,
            token: String? = null,
        ): RestTestClient.ResponseSpec =
            client
                .method(HttpMethod.valueOf(method))
                .uri(uri)
                .apply { if (token != null) header("Authorization", "Bearer $token") }
                .header("X-User-Id", "forged")
                .header("x-user-role", "admin")
                .exchange()

        beforeTest { catalog.reset() }

        test("관리자 토큰이면 분류 · 상품의 관리자 경로는 GET 도 쓰기도 catalog 로 넘어간다") {
            ADMIN_REQUESTS.forEach { (method, uri) ->
                catalog.reset()

                call(method, uri, adminToken()).expectStatus().isOk

                catalog.lastRequestLine.get() shouldBe "$method $uri"
            }
        }

        test("관리자 경로로 넘어가는 요청은 클라이언트가 보낸 X-User-* 를 지우고 X-User-Id 에 토큰의 sub 를 싣는다") {
            ADMIN_REQUESTS.forEach { (method, uri) ->
                catalog.reset()

                call(method, uri, adminToken()).expectStatus().isOk

                val headers = catalog.lastHeaders.get().shouldNotBeNull()
                headers["X-User-Id"] shouldBe listOf(ADMIN_ID)
                headers.getFirst("X-User-Role").shouldBeNull()
            }
        }

        test("회원 토큰이면 관리자 경로는 403 이고 catalog 에 닿지 않는다") {
            ADMIN_REQUESTS.forEach { (method, uri) ->
                call(method, uri, TestTokens.token(subject = MEMBER_ID, scope = "USER"))
                    .expectStatus()
                    .isEqualTo(HttpStatus.FORBIDDEN)
            }

            catalog.lastRequestLine.get().shouldBeNull()
        }

        test("토큰이 없으면 관리자 경로의 쓰기와 상품 목록은 401 이고 catalog 에 닿지 않는다") {
            ADMIN_REQUESTS.filterNot { it == "GET" to "/api/admin/categories" }.forEach { (method, uri) ->
                call(method, uri).expectStatus().isEqualTo(HttpStatus.UNAUTHORIZED)
            }

            catalog.lastRequestLine.get().shouldBeNull()
        }

        test("catalog 의 것이 아닌 관리자 경로는 관리자 토큰이어도 catalog 로 넘어가지 않는다") {
            call("GET", "/api/admin/inventory/P0001", adminToken()).expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
            call("GET", "/api/admin/unknown", adminToken()).expectStatus().isNotFound

            catalog.lastRequestLine.get().shouldBeNull()
        }
    }

    companion object {
        private const val ADMIN_ID = "0b9f4c1e-6f0a-4a57-9d55-1c2f3a4b5c6d"
        private const val MEMBER_ID = "7a1d2e3f-4b5c-4d6e-8f90-a1b2c3d4e5f6"

        private val ADMIN_REQUESTS =
            listOf(
                "GET" to "/api/admin/categories",
                "POST" to "/api/admin/categories",
                "PATCH" to "/api/admin/categories/C0001",
                "POST" to "/api/admin/categories/C0001/deactivate",
                "GET" to "/api/admin/products?status=DRAFT&size=5",
                "POST" to "/api/admin/products",
                "POST" to "/api/admin/products/P0001/publish",
            )

        private val catalog = Downstream()

        private fun adminToken(): String = TestTokens.token(subject = ADMIN_ID, scope = "USER ADMIN")

        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) {
            registry.add("commerce.jwt.public-key") { TestTokens.publicKeyPem() }
            registry.add("spring.cloud.discovery.client.simple.instances.catalog-service[0].uri") { catalog.uri }
        }
    }
}
