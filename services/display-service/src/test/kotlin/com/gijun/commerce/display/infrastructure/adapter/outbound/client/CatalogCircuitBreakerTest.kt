package com.gijun.commerce.display.infrastructure.adapter.outbound.client

import com.gijun.commerce.display.infrastructure.adapter.outbound.client.CatalogClientFixture.catalog
import com.gijun.commerce.shared.infrastructure.kafka.InfrastructureUnavailableException
import feign.FeignException
import io.github.resilience4j.circuitbreaker.CallNotPermittedException
import io.github.resilience4j.circuitbreaker.CircuitBreaker
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.micrometer.core.instrument.MeterRegistry
import org.springframework.boot.health.contributor.HealthIndicator
import org.springframework.context.ConfigurableApplicationContext

private const val EMPTY_PAGE = """{"data":{"items":[],"nextCursor":null}}"""

@DisplayName("catalog 조회의 서킷 브레이커")
class CatalogCircuitBreakerTest :
    FunSpec({
        fun ConfigurableApplicationContext.circuit(): CircuitBreaker =
            getBean(CircuitBreakerRegistry::class.java).allCircuitBreakers.single()

        fun withCatalog(
            vararg overrides: String,
            block: (FakeCatalog, ConfigurableApplicationContext) -> Unit,
        ) {
            FakeCatalog().use { catalog ->
                CatalogClientFixture.start(catalog.address, *overrides).use { context -> block(catalog, context) }
            }
        }

        test("5xx 가 열 번 이어지면 서킷이 열리고 그 뒤에는 catalog 를 부르지 않는다") {
            withCatalog { catalog, context ->
                catalog.status = 503
                repeat(10) { shouldThrow<InfrastructureUnavailableException> { context.catalog().fetchPublishedProducts(50, null) } }

                context.circuit().state shouldBe CircuitBreaker.State.OPEN
                shouldThrow<InfrastructureUnavailableException> { context.catalog().fetchPublishedProducts(50, null) }
                    .cause
                    .shouldBeInstanceOf<CallNotPermittedException>()
                catalog.requests.size shouldBe 10
            }
        }

        test("대기 시간이 지나 catalog 가 돌아오면 서킷이 닫힌다") {
            withCatalog("resilience4j.circuitbreaker.configs.default.wait-duration-in-open-state=200ms") { catalog, context ->
                catalog.status = 503
                repeat(10) { shouldThrow<InfrastructureUnavailableException> { context.catalog().fetchPublishedProducts(50, null) } }
                context.circuit().state shouldBe CircuitBreaker.State.OPEN

                catalog.status = 200
                catalog.body = EMPTY_PAGE
                Thread.sleep(300)
                repeat(3) { context.catalog().fetchPublishedProducts(50, null).nextCursor shouldBe null }

                context.circuit().state shouldBe CircuitBreaker.State.CLOSED
            }
        }

        test("4xx 는 여러 번 받아도 실패로 세지 않아 서킷이 열리지 않는다") {
            withCatalog { catalog, context ->
                catalog.status = 400
                repeat(30) {
                    shouldThrow<FeignException.FeignClientException> { context.catalog().fetchPublishedProducts(50, "bad") }
                }

                context.circuit().state shouldBe CircuitBreaker.State.CLOSED
                context.circuit().metrics.numberOfFailedCalls shouldBe 0
                catalog.requests.size shouldBe 30
            }
        }

        test("서킷의 상태는 지표로 나가고 health 에는 넣지 않는다") {
            withCatalog { catalog, context ->
                catalog.body = EMPTY_PAGE
                context.catalog().fetchPublishedProducts(50, null)

                context
                    .getBean(MeterRegistry::class.java)
                    .find("resilience4j.circuitbreaker.state")
                    .gauges()
                    .shouldNotBeEmpty()
                context
                    .getBeansOfType(HealthIndicator::class.java)
                    .keys
                    .filter { it.contains("circuitBreaker", ignoreCase = true) }
                    .shouldBeEmpty()
            }
        }
    })
