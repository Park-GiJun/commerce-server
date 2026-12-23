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
import io.kotest.matchers.collections.shouldHaveAtLeastSize
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.core.env.Environment
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource

@DisplayName("설정에 있는 모든 라우트의 신원 헤더")
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = ["spring.config.import=file:$GATEWAY_CONFIG", "spring.cloud.discovery.enabled=true"],
)
class EveryRouteIdentityTest : FunSpec() {
    @Autowired
    lateinit var environment: Environment

    init {
        extension(SpringExtension())

        val port by lazy { environment.getRequiredProperty("local.server.port").toInt() }

        beforeTest { downstream.reset() }

        test("어느 라우트로 가든 클라이언트의 X-User-* 는 대소문자와 상관없이 지워지고 X-User-Id 는 토큰의 sub 하나다") {
            GatewayRoutes.services shouldHaveAtLeastSize 8

            GatewayRoutes.paths.forEach { pattern ->
                val path = pattern.replace("**", "probe")
                withClue(path) {
                    downstream.reset()

                    rawRequest(port, "GET", path, FORGED + ("Authorization" to "Bearer ${TestTokens.token(ADMIN_ID, "USER ADMIN")}"))
                        .status shouldBe 200

                    downstream.received shouldHaveSize 1
                    val identity =
                        downstream.received
                            .single()
                            .headers
                            .filterKeys { it.startsWith("X-User-", ignoreCase = true) }
                    identity shouldBe mapOf("X-user-id" to listOf(ADMIN_ID))
                }
            }
        }

        test("Connection 헤더에 X-User-Id 를 적어도 토큰의 sub 가 실린다") {
            val headers = listOf("Authorization" to "Bearer ${TestTokens.token(ADMIN_ID)}", "Connection" to "X-User-Id")

            rawRequest(port, "GET", "/api/orders/1", headers).status shouldBe 200

            downstream.received.single().headers["X-User-Id"] shouldBe listOf(ADMIN_ID)
        }
    }

    companion object {
        private const val ADMIN_ID = "0b9f4c1e-6f0a-4a57-9d55-1c2f3a4b5c6d"
        private val FORGED =
            listOf("X-User-Id" to "forged", "x-user-id" to "forged", "x-UsEr-Role" to "ADMIN", "X-USER-ANYTHING" to "1")

        private val downstream = Downstream()

        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) = GatewayRoutes.register(registry, downstream)
    }
}
