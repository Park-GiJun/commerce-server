package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product

import com.gijun.commerce.catalog.application.dto.command.CreateProductCommand
import com.gijun.commerce.catalog.application.dto.command.PublishProductCommand
import com.gijun.commerce.catalog.application.dto.result.CreateProductResult
import com.gijun.commerce.catalog.application.dto.result.PublishProductResult
import com.gijun.commerce.catalog.application.port.inbound.CreateProductUseCase
import com.gijun.commerce.catalog.application.port.inbound.PublishProductUseCase
import com.gijun.commerce.catalog.domain.category.exception.CategoryInactiveException
import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.domain.product.exception.ProductNotFoundException
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.kernel.exception.DomainException
import com.gijun.commerce.shared.web.GlobalExceptionHandler
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import org.springframework.test.web.reactive.server.WebTestClient

@DisplayName("상품 관리자 명령 웹 어댑터: 공개")
class ProductAdminCommandWebAdapterPublishTest :
    FunSpec({
        val actor = UserId("22222222-2222-4222-8222-222222222222")
        val received = mutableListOf<PublishProductCommand>()
        var failure: DomainException? = null
        val createProduct =
            object : CreateProductUseCase {
                override suspend fun createProduct(command: CreateProductCommand): CreateProductResult = error("공개 테스트는 등록을 부르지 않는다")
            }
        val publishProduct =
            object : PublishProductUseCase {
                override suspend fun publishProduct(command: PublishProductCommand): PublishProductResult {
                    received += command
                    failure?.let { throw it }
                    return PublishProductResult(command.productId, ProductStatus.PUBLISHED)
                }
            }
        val client =
            WebTestClient
                .bindToController(ProductAdminCommandWebAdapter(createProduct, publishProduct))
                .controllerAdvice(GlobalExceptionHandler())
                .apiVersioning { it.useRequestHeader("X-API-Version").setDefaultVersion("1").addSupportedVersions("1") }
                .build()

        fun publish(
            productId: String = "P0007",
            userId: String? = actor.value,
        ): WebTestClient.ResponseSpec =
            client
                .post()
                .uri("/api/admin/products/{productId}/publish", productId)
                .apply { userId?.let { header("X-User-Id", it) } }
                .exchange()

        beforeTest {
            received.clear()
            failure = null
        }

        test("POST /api/admin/products/{productId}/publish 는 200 과 productId · PUBLISHED 를 주고, 경로의 상품과 X-User-Id 의 행위자를 커맨드로 넘긴다") {
            publish()
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.error")
                .doesNotExist()
                .jsonPath("$.data.productId")
                .isEqualTo("P0007")
                .jsonPath("$.data.status")
                .isEqualTo("PUBLISHED")

            received shouldContainExactly listOf(PublishProductCommand(ProductId("P0007"), actor))
        }

        test("productId 가 상품 ID 형식이 아니면 400 INVALID_REQUEST 이고 UseCase 를 부르지 않는다") {
            listOf("7", "p0007", "C0007", "P123", "P1234567890").forEach { productId ->
                publish(productId = productId)
                    .expectStatus()
                    .isBadRequest
                    .expectBody()
                    .jsonPath("$.data")
                    .doesNotExist()
                    .jsonPath("$.error.code")
                    .isEqualTo("INVALID_REQUEST")
            }

            received.shouldBeEmpty()
        }

        test("X-User-Id 헤더가 없으면 프레임워크의 400 이고 UseCase 를 부르지 않는다") {
            publish(userId = null)
                .expectStatus()
                .isBadRequest
                .expectBody()
                .jsonPath("$.data")
                .doesNotExist()
                .jsonPath("$.error.code")
                .isEqualTo("BAD_REQUEST")

            received.shouldBeEmpty()
        }

        test("X-User-Id 가 UUID 형식이 아니면 400 INVALID_REQUEST 이고 UseCase 를 부르지 않는다") {
            listOf("user-1", "", "22222222-2222-4222-8222-22222222222").forEach { userId ->
                publish(userId = userId)
                    .expectStatus()
                    .isBadRequest
                    .expectBody()
                    .jsonPath("$.data")
                    .doesNotExist()
                    .jsonPath("$.error.code")
                    .isEqualTo("INVALID_REQUEST")
            }

            received.shouldBeEmpty()
        }

        test("UseCase 의 예외는 F001 §6 의 status 와 코드로 나간다") {
            listOf(
                ProductNotFoundException("P0007") to (404 to "PRODUCT_NOT_FOUND"),
                CategoryInactiveException("C0003") to (422 to "CATEGORY_INACTIVE"),
            ).forEach { (exception, expected) ->
                failure = exception

                publish()
                    .expectStatus()
                    .isEqualTo(expected.first)
                    .expectBody()
                    .jsonPath("$.data")
                    .doesNotExist()
                    .jsonPath("$.error.code")
                    .isEqualTo(expected.second)
            }
        }
    })
