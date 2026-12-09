package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category

import com.gijun.commerce.catalog.application.dto.command.CreateCategoryCommand
import com.gijun.commerce.catalog.application.dto.result.CreateCategoryResult
import com.gijun.commerce.catalog.application.port.inbound.CreateCategoryUseCase
import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.catalog.shared.domain.exception.CategoryDepthExceededException
import com.gijun.commerce.catalog.shared.domain.exception.CategoryInactiveException
import com.gijun.commerce.catalog.shared.domain.exception.CategoryNameDuplicatedException
import com.gijun.commerce.catalog.shared.domain.exception.CategoryNotFoundException
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.kernel.exception.DomainException
import com.gijun.commerce.shared.web.GlobalExceptionHandler
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient

class CategoryAdminCommandWebAdapterTest :
    FunSpec({
        val received = mutableListOf<CreateCategoryCommand>()
        var failure: DomainException? = null
        val createCategory =
            object : CreateCategoryUseCase {
                override suspend fun createCategory(command: CreateCategoryCommand): CreateCategoryResult {
                    received += command
                    failure?.let { throw it }
                    return CreateCategoryResult(CategoryId("C0007"))
                }
            }
        val client =
            WebTestClient
                .bindToController(CategoryAdminCommandWebAdapter(createCategory))
                .controllerAdvice(GlobalExceptionHandler())
                .apiVersioning { it.useRequestHeader("X-API-Version").setDefaultVersion("1").addSupportedVersions("1") }
                .build()

        fun post(body: String): WebTestClient.ResponseSpec =
            client
                .post()
                .uri("/api/admin/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()

        beforeTest {
            received.clear()
            failure = null
        }

        test("POST /api/admin/categories 는 201 과 categoryId 를 주고, 상위 분류와 앞뒤 공백을 지운 이름을 커맨드로 넘긴다") {
            post("""{"parentId":"C0002","name":"  머그컵 "}""")
                .expectStatus()
                .isCreated
                .expectBody()
                .jsonPath("$.error")
                .doesNotExist()
                .jsonPath("$.data.categoryId")
                .isEqualTo("C0007")

            received shouldContainExactly listOf(CreateCategoryCommand(CategoryId("C0002"), CategoryName("머그컵")))
        }

        test("parentId 가 없거나 null 이면 대분류를 만드는 커맨드다") {
            post("""{"name":"주방"}""").expectStatus().isCreated
            post("""{"parentId":null,"name":"가전"}""").expectStatus().isCreated

            received shouldContainExactly
                listOf(CreateCategoryCommand(null, CategoryName("주방")), CreateCategoryCommand(null, CategoryName("가전")))
        }

        test("이름이 없거나 비었거나 30자를 넘으면 400 INVALID_REQUEST 이고 UseCase 를 부르지 않는다") {
            listOf("""{}""", """{"name":null}""", """{"name":"   "}""", """{"name":"${"가".repeat(31)}"}""").forEach { body ->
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

        test("형식이 틀린 parentId 는 400 INVALID_REQUEST 다") {
            post("""{"parentId":"X1","name":"식기"}""")
                .expectStatus()
                .isBadRequest
                .expectBody()
                .jsonPath("$.error.code")
                .isEqualTo("INVALID_REQUEST")

            received.shouldBeEmpty()
        }

        test("UseCase 의 예외는 F001 §6 의 status 와 코드로 나간다") {
            listOf(
                CategoryNotFoundException("C0002") to (404 to "CATEGORY_NOT_FOUND"),
                CategoryInactiveException("C0002") to (422 to "CATEGORY_INACTIVE"),
                CategoryDepthExceededException("C0002") to (422 to "CATEGORY_DEPTH_EXCEEDED"),
                CategoryNameDuplicatedException("식기") to (409 to "CATEGORY_NAME_DUPLICATED"),
            ).forEach { (exception, expected) ->
                failure = exception

                post("""{"parentId":"C0002","name":"식기"}""")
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
