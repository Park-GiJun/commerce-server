package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product

import com.gijun.commerce.catalog.application.dto.command.CreateProductCommand
import com.gijun.commerce.catalog.application.dto.command.PublishProductCommand
import com.gijun.commerce.catalog.application.dto.result.CreateProductResult
import com.gijun.commerce.catalog.application.dto.result.PublishProductResult
import com.gijun.commerce.catalog.application.port.inbound.CreateProductUseCase
import com.gijun.commerce.catalog.application.port.inbound.PublishProductUseCase
import com.gijun.commerce.catalog.domain.category.exception.CategoryInactiveException
import com.gijun.commerce.catalog.domain.category.exception.CategoryNotFoundException
import com.gijun.commerce.catalog.domain.category.exception.CategoryNotLeafException
import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.domain.product.vo.ProductDescription
import com.gijun.commerce.catalog.domain.product.vo.ProductName
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.kernel.exception.DomainException
import com.gijun.commerce.shared.web.GlobalExceptionHandler
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient

@DisplayName("상품 관리자 명령 웹 어댑터")
class ProductAdminCommandWebAdapterTest :
    FunSpec({
        val actor = UserId("22222222-2222-4222-8222-222222222222")
        val received = mutableListOf<CreateProductCommand>()
        var failure: DomainException? = null
        val createProduct =
            object : CreateProductUseCase {
                override suspend fun createProduct(command: CreateProductCommand): CreateProductResult {
                    received += command
                    failure?.let { throw it }
                    return CreateProductResult(ProductId("P0007"), ProductStatus.DRAFT)
                }
            }
        val publishProduct =
            object : PublishProductUseCase {
                override suspend fun publishProduct(command: PublishProductCommand): PublishProductResult = error("등록 테스트는 공개를 부르지 않는다")
            }
        val client =
            WebTestClient
                .bindToController(ProductAdminCommandWebAdapter(createProduct, publishProduct))
                .controllerAdvice(GlobalExceptionHandler())
                .apiVersioning { it.useRequestHeader("X-API-Version").setDefaultVersion("1").addSupportedVersions("1") }
                .build()

        fun post(
            body: String,
            userId: String? = actor.value,
        ): WebTestClient.ResponseSpec =
            client
                .post()
                .uri("/api/admin/products")
                .apply { userId?.let { header("X-User-Id", it) } }
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()

        beforeTest {
            received.clear()
            failure = null
        }

        test("POST /api/admin/products 는 201 과 productId · DRAFT 를 주고, 앞뒤 공백을 지운 값과 X-User-Id 의 행위자를 커맨드로 넘긴다") {
            post("""{"categoryId":"C0003","name":"  흰 머그컵 ","description":" 350ml ","price":12000,"imageUrl":"/images/mug.webp"}""")
                .expectStatus()
                .isCreated
                .expectBody()
                .jsonPath("$.error")
                .doesNotExist()
                .jsonPath("$.data.productId")
                .isEqualTo("P0007")
                .jsonPath("$.data.status")
                .isEqualTo("DRAFT")

            received shouldContainExactly
                listOf(
                    CreateProductCommand(
                        CategoryId("C0003"),
                        ProductName("흰 머그컵"),
                        ProductDescription("350ml"),
                        Money(12_000),
                        ImageUrl("/images/mug.webp"),
                        actor,
                    ),
                )
        }

        test("설명과 imageUrl 이 없으면 빈 설명 · 이미지 없음으로 넘긴다") {
            post("""{"categoryId":"C0003","name":"흰 머그컵","price":12000}""").expectStatus().isCreated

            received shouldContainExactly
                listOf(
                    CreateProductCommand(CategoryId("C0003"), ProductName("흰 머그컵"), ProductDescription(""), Money(12_000), null, actor),
                )
        }

        test("이름 100자 · 설명 1,000자 · 가격 1원 · imageUrl 2,048자는 경계 안이라 받는다") {
            val name = "가".repeat(100)
            val description = "나".repeat(1_000)
            val imageUrl = "/" + "a".repeat(2_047)

            post("""{"categoryId":"C0003","name":"$name","description":"$description","price":1,"imageUrl":"$imageUrl"}""")
                .expectStatus()
                .isCreated

            received shouldContainExactly
                listOf(
                    CreateProductCommand(
                        CategoryId("C0003"),
                        ProductName(name),
                        ProductDescription(description),
                        Money(1),
                        ImageUrl(imageUrl),
                        actor,
                    ),
                )
        }

        test("칸이 빠졌거나 규칙에 어긋나면 400 INVALID_REQUEST 이고 UseCase 를 부르지 않는다") {
            listOf(
                """{"name":"흰 머그컵","price":12000}""",
                """{"categoryId":"X1","name":"흰 머그컵","price":12000}""",
                """{"categoryId":"C0003","price":12000}""",
                """{"categoryId":"C0003","name":"   ","price":12000}""",
                """{"categoryId":"C0003","name":"${"가".repeat(101)}","price":12000}""",
                """{"categoryId":"C0003","name":"흰 머그컵","description":"${"가".repeat(1001)}","price":12000}""",
                """{"categoryId":"C0003","name":"흰 머그컵"}""",
                """{"categoryId":"C0003","name":"흰 머그컵","price":0}""",
                """{"categoryId":"C0003","name":"흰 머그컵","price":-1}""",
                """{"categoryId":"C0003","name":"흰 머그컵","price":12000,"imageUrl":"ftp://x/y.png"}""",
                """{"categoryId":"C0003","name":"흰 머그컵","price":12000,"imageUrl":""}""",
                """{"categoryId":"C0003","name":"흰 머그컵","price":12000,"imageUrl":"/${"a".repeat(2_048)}"}""",
            ).forEach { body ->
                post(body)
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
                CategoryNotFoundException("C0003") to (404 to "CATEGORY_NOT_FOUND"),
                CategoryInactiveException("C0003") to (422 to "CATEGORY_INACTIVE"),
                CategoryNotLeafException("C0002") to (422 to "CATEGORY_NOT_LEAF"),
            ).forEach { (exception, expected) ->
                failure = exception

                post("""{"categoryId":"C0003","name":"흰 머그컵","price":12000}""")
                    .expectStatus()
                    .isEqualTo(expected.first)
                    .expectBody()
                    .jsonPath("$.data")
                    .doesNotExist()
                    .jsonPath("$.error.code")
                    .isEqualTo(expected.second)
            }
        }

        test("X-User-Id 헤더가 없으면 프레임워크의 400 이고 UseCase 를 부르지 않는다") {
            listOf(
                post("""{"categoryId":"C0003","name":"흰 머그컵","price":12000}""", userId = null),
            ).forEach { response ->
                response
                    .expectStatus()
                    .isBadRequest
                    .expectBody()
                    .jsonPath("$.data")
                    .doesNotExist()
                    .jsonPath("$.error.code")
                    .isEqualTo("BAD_REQUEST")
            }

            received.shouldBeEmpty()
        }

        test("X-User-Id 가 UUID 형식이 아니면 400 INVALID_REQUEST 이고 UseCase 를 부르지 않는다") {
            listOf("user-1", "", "22222222-2222-4222-8222-22222222222").forEach { userId ->
                listOf(
                    post("""{"categoryId":"C0003","name":"흰 머그컵","price":12000}""", userId = userId),
                ).forEach { response ->
                    response
                        .expectStatus()
                        .isBadRequest
                        .expectBody()
                        .jsonPath("$.data")
                        .doesNotExist()
                        .jsonPath("$.error.code")
                        .isEqualTo("INVALID_REQUEST")
                }
            }

            received.shouldBeEmpty()
        }
    })
