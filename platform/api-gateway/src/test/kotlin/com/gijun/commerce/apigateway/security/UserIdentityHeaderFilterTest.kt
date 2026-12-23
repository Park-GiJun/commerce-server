package com.gijun.commerce.apigateway.security

import com.gijun.commerce.apigateway.support.Downstream
import com.gijun.commerce.apigateway.support.TestTokens
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.extensions.spring.SpringExtension
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import java.time.Instant
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.core.env.Environment
import org.springframework.http.HttpStatus
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.client.RestTestClient

@DisplayName("gateway 인증과 신원 헤더")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UserIdentityHeaderFilterTest : FunSpec() {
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

        beforeTest { downstream.lastHeaders.set(null) }

        test("인증 없이 통과하는 경로에서도 클라이언트가 보낸 X-User-* 는 지운다") {
            client
                .get()
                .uri("/api/products/P0001")
                .header("X-User-Id", "forged")
                .header("x-user-role", "admin")
                .exchange()
                .expectStatus()
                .isOk

            val headers = downstream.lastHeaders.get().shouldNotBeNull()
            headers.getFirst("X-User-Id").shouldBeNull()
            headers.getFirst("X-User-Role").shouldBeNull()
        }

        test("공개 조회 GET /api/categories · /api/products 는 토큰 없이 통과한다") {
            listOf("/api/categories", "/api/products", "/api/products?categoryId=C0001&q=usb", "/api/products/P0001").forEach { uri ->
                downstream.lastHeaders.set(null)

                client
                    .get()
                    .uri(uri)
                    .exchange()
                    .expectStatus()
                    .isOk

                downstream.lastHeaders.get().shouldNotBeNull()
            }
        }

        test("분류의 쓰기와 관리자 조회는 토큰 없이 401 이다") {
            client
                .post()
                .uri("/api/categories")
                .exchange()
                .expectStatus()
                .isEqualTo(HttpStatus.UNAUTHORIZED)
            client
                .get()
                .uri("/api/admin/categories")
                .exchange()
                .expectStatus()
                .isEqualTo(HttpStatus.UNAUTHORIZED)

            downstream.lastHeaders.get().shouldBeNull()
        }

        test("유효한 토큰이면 X-User-Id 는 sub 이고 위조한 값을 덮어쓴다") {
            client
                .get()
                .uri("/api/orders")
                .header("Authorization", "Bearer ${TestTokens.token(subject = "user-1")}")
                .header("X-User-Id", "forged")
                .exchange()
                .expectStatus()
                .isOk

            val headers = downstream.lastHeaders.get().shouldNotBeNull()
            headers["X-User-Id"] shouldBe listOf("user-1")
        }

        test("토큰 없이 보호 경로를 부르면 401") {
            client
                .get()
                .uri("/api/orders")
                .exchange()
                .expectStatus()
                .isEqualTo(HttpStatus.UNAUTHORIZED)

            downstream.lastHeaders.get().shouldBeNull()
        }

        test("iss 가 다르면 401") {
            client
                .get()
                .uri("/api/orders")
                .header("Authorization", "Bearer ${TestTokens.token(issuer = "someone-else")}")
                .exchange()
                .expectStatus()
                .isEqualTo(HttpStatus.UNAUTHORIZED)
        }

        test("허용 오차 30초를 넘겨 만료된 토큰이면 401") {
            client
                .get()
                .uri("/api/orders")
                .header("Authorization", "Bearer ${TestTokens.token(expiresAt = Instant.now().minusSeconds(31 + 5))}")
                .exchange()
                .expectStatus()
                .isEqualTo(HttpStatus.UNAUTHORIZED)
        }

        test("만료됐어도 허용 오차 30초 안이면 통과한다") {
            client
                .get()
                .uri("/api/orders")
                .header("Authorization", "Bearer ${TestTokens.token(expiresAt = Instant.now().minusSeconds(10))}")
                .exchange()
                .expectStatus()
                .isOk
        }

        test("공개키에 kid 가 없으므로 kid 를 적은 토큰은 401") {
            client
                .get()
                .uri("/api/orders")
                .header("Authorization", "Bearer ${TestTokens.token(keyId = "k1")}")
                .exchange()
                .expectStatus()
                .isEqualTo(HttpStatus.UNAUTHORIZED)
        }

        test("다른 키로 서명한 토큰이면 401") {
            client
                .get()
                .uri("/api/orders")
                .header("Authorization", "Bearer ${TestTokens.token(signingKey = TestTokens.newKeyPair())}")
                .exchange()
                .expectStatus()
                .isEqualTo(HttpStatus.UNAUTHORIZED)
        }
    }

    companion object {
        private val downstream = Downstream()

        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) {
            registry.add("commerce.jwt.public-key") { TestTokens.publicKeyPem() }
            registry.add("spring.cloud.gateway.server.webmvc.routes[0].id") { "downstream" }
            registry.add("spring.cloud.gateway.server.webmvc.routes[0].uri") { downstream.uri }
            registry.add("spring.cloud.gateway.server.webmvc.routes[0].predicates[0]") { "Path=/api/**" }
        }
    }
}
