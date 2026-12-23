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

@DisplayName("gateway 의 display 라우트")
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = [
        "spring.config.import=file:../config-server/src/main/resources/config-repo/api-gateway.yml",
        "spring.cloud.discovery.enabled=true",
    ],
)
class DisplayRouteTest : FunSpec() {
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
                .exchange()

        beforeTest { display.reset() }

        test("행사 · 기획전 · 순위의 공개 조회는 토큰 없이 display 로 넘어가고 클라이언트의 X-User-Id 는 지워진다") {
            PUBLIC_REQUESTS.forEach { uri ->
                display.reset()

                call("GET", uri).expectStatus().isOk

                display.lastRequestLine.get() shouldBe "GET $uri"
                display.lastHeaders
                    .get()
                    .shouldNotBeNull()
                    .getFirst("X-User-Id")
                    .shouldBeNull()
            }
        }

        test("맞춤상품은 토큰이 없으면 401 이고, 회원 토큰이면 X-User-Id 에 토큰의 sub 를 싣고 넘어간다") {
            call("GET", RECOMMENDATIONS).expectStatus().isEqualTo(HttpStatus.UNAUTHORIZED)
            display.lastRequestLine.get().shouldBeNull()

            call("GET", RECOMMENDATIONS, memberToken()).expectStatus().isOk

            display.lastRequestLine.get() shouldBe "GET $RECOMMENDATIONS"
            display.lastHeaders.get().shouldNotBeNull()["X-User-Id"] shouldBe listOf(MEMBER_ID)
        }

        test("공개 경로의 쓰기는 토큰이 없으면 401 이다") {
            call("POST", "/api/display/promotions").expectStatus().isEqualTo(HttpStatus.UNAUTHORIZED)

            display.lastRequestLine.get().shouldBeNull()
        }

        test("관리자 토큰이면 전시의 관리자 경로는 조회도 쓰기도 display 로 넘어간다") {
            ADMIN_REQUESTS.forEach { (method, uri) ->
                display.reset()

                call(method, uri, adminToken()).expectStatus().isOk

                display.lastRequestLine.get() shouldBe "$method $uri"
                display.lastHeaders.get().shouldNotBeNull()["X-User-Id"] shouldBe listOf(ADMIN_ID)
            }
        }

        test("회원 토큰이면 전시의 관리자 경로는 403, 토큰이 없으면 401 이고 display 에 닿지 않는다") {
            ADMIN_REQUESTS.forEach { (method, uri) ->
                call(method, uri, memberToken()).expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
                call(method, uri).expectStatus().isEqualTo(HttpStatus.UNAUTHORIZED)
            }

            display.lastRequestLine.get().shouldBeNull()
        }
    }

    companion object {
        private const val ADMIN_ID = "0b9f4c1e-6f0a-4a57-9d55-1c2f3a4b5c6d"
        private const val MEMBER_ID = "7a1d2e3f-4b5c-4d6e-8f90-a1b2c3d4e5f6"
        private const val EXHIBITION_ID = "3f2b1c0d-9e8f-4a7b-8c6d-5e4f3a2b1c0d"
        private const val RECOMMENDATIONS = "/api/display/recommendations/me?size=5"

        private val PUBLIC_REQUESTS =
            listOf(
                "/api/display/promotions",
                "/api/display/exhibitions",
                "/api/display/exhibitions/$EXHIBITION_ID",
                "/api/display/rankings/popular?size=10",
                "/api/display/rankings/realtime",
            )

        private val ADMIN_REQUESTS =
            listOf(
                "GET" to "/api/admin/display/promotions?status=DRAFT",
                "POST" to "/api/admin/display/promotions",
                "POST" to "/api/admin/display/promotions/$EXHIBITION_ID/publish",
                "POST" to "/api/admin/display/promotions/$EXHIBITION_ID/end",
                "GET" to "/api/admin/display/exhibitions",
                "GET" to "/api/admin/display/exhibitions/$EXHIBITION_ID",
                "POST" to "/api/admin/display/exhibitions",
                "POST" to "/api/admin/display/exhibitions/$EXHIBITION_ID/publish",
                "POST" to "/api/admin/display/exhibitions/$EXHIBITION_ID/end",
            )

        private val display = Downstream()

        private fun adminToken(): String = TestTokens.token(subject = ADMIN_ID, scope = "USER ADMIN")

        private fun memberToken(): String = TestTokens.token(subject = MEMBER_ID, scope = "USER")

        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) {
            registry.add("commerce.jwt.public-key") { TestTokens.publicKeyPem() }
            registry.add("spring.cloud.discovery.client.simple.instances.display-service[0].uri") { display.uri }
        }
    }
}
