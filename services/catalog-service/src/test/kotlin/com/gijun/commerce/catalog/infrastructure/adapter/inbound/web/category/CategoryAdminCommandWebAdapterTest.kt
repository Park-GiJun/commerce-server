package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category

import com.gijun.commerce.catalog.application.dto.command.CreateCategoryCommand
import com.gijun.commerce.catalog.application.dto.command.DeactivateCategoryCommand
import com.gijun.commerce.catalog.application.dto.command.RenameCategoryCommand
import com.gijun.commerce.catalog.application.dto.result.CreateCategoryResult
import com.gijun.commerce.catalog.application.dto.result.DeactivateCategoryResult
import com.gijun.commerce.catalog.application.dto.result.RenameCategoryResult
import com.gijun.commerce.catalog.application.port.inbound.CreateCategoryUseCase
import com.gijun.commerce.catalog.application.port.inbound.DeactivateCategoryUseCase
import com.gijun.commerce.catalog.application.port.inbound.RenameCategoryUseCase
import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.category.exception.CategoryDepthExceededException
import com.gijun.commerce.catalog.domain.category.exception.CategoryHasActiveChildrenException
import com.gijun.commerce.catalog.domain.category.exception.CategoryInactiveException
import com.gijun.commerce.catalog.domain.category.exception.CategoryNameDuplicatedException
import com.gijun.commerce.catalog.domain.category.exception.CategoryNotFoundException
import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.kernel.exception.DomainException
import com.gijun.commerce.shared.web.GlobalExceptionHandler
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient

@DisplayName("분류 관리자 명령 웹 어댑터")
class CategoryAdminCommandWebAdapterTest :
    FunSpec({
        val actor = UserId("22222222-2222-4222-8222-222222222222")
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
        val renamed = mutableListOf<RenameCategoryCommand>()
        val renameCategory =
            object : RenameCategoryUseCase {
                override suspend fun renameCategory(command: RenameCategoryCommand): RenameCategoryResult {
                    renamed += command
                    failure?.let { throw it }
                    return RenameCategoryResult(command.categoryId)
                }
            }
        val deactivated = mutableListOf<DeactivateCategoryCommand>()
        val deactivateCategory =
            object : DeactivateCategoryUseCase {
                override suspend fun deactivateCategory(command: DeactivateCategoryCommand): DeactivateCategoryResult {
                    deactivated += command
                    failure?.let { throw it }
                    return DeactivateCategoryResult(command.categoryId, CategoryStatus.INACTIVE)
                }
            }
        val client =
            WebTestClient
                .bindToController(CategoryAdminCommandWebAdapter(createCategory, renameCategory, deactivateCategory))
                .controllerAdvice(GlobalExceptionHandler())
                .apiVersioning { it.useRequestHeader("X-API-Version").setDefaultVersion("1").addSupportedVersions("1") }
                .build()

        fun post(
            body: String,
            userId: String? = actor.value,
        ): WebTestClient.ResponseSpec =
            client
                .post()
                .uri("/api/admin/categories")
                .apply { userId?.let { header("X-User-Id", it) } }
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()

        fun patch(
            categoryId: String,
            body: String,
            userId: String? = actor.value,
        ): WebTestClient.ResponseSpec =
            client
                .patch()
                .uri("/api/admin/categories/{categoryId}", categoryId)
                .apply { userId?.let { header("X-User-Id", it) } }
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()

        fun deactivate(
            categoryId: String,
            userId: String? = actor.value,
        ): WebTestClient.ResponseSpec =
            client
                .post()
                .uri("/api/admin/categories/{categoryId}/deactivate", categoryId)
                .apply { userId?.let { header("X-User-Id", it) } }
                .exchange()

        beforeTest {
            received.clear()
            renamed.clear()
            deactivated.clear()
            failure = null
        }

        test("POST /api/admin/categories 는 201 과 categoryId 를 주고, 상위 분류 · 앞뒤 공백을 지운 이름 · X-User-Id 의 행위자를 커맨드로 넘긴다") {
            post("""{"parentId":"C0002","name":"  머그컵 "}""")
                .expectStatus()
                .isCreated
                .expectBody()
                .jsonPath("$.error")
                .doesNotExist()
                .jsonPath("$.data.categoryId")
                .isEqualTo("C0007")

            received shouldContainExactly listOf(CreateCategoryCommand(CategoryId("C0002"), CategoryName("머그컵"), actor))
        }

        test("parentId 가 없거나 null 이면 대분류를 만드는 커맨드다") {
            post("""{"name":"주방"}""").expectStatus().isCreated
            post("""{"parentId":null,"name":"가전"}""").expectStatus().isCreated

            received shouldContainExactly
                listOf(CreateCategoryCommand(null, CategoryName("주방"), actor), CreateCategoryCommand(null, CategoryName("가전"), actor))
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

        test("PATCH /api/admin/categories/{categoryId} 는 200 과 categoryId 를 주고, 경로의 분류 · 앞뒤 공백을 지운 이름 · X-User-Id 의 행위자를 커맨드로 넘긴다") {
            patch("C0003", """{"name":"  식기 "}""")
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.error")
                .doesNotExist()
                .jsonPath("$.data.categoryId")
                .isEqualTo("C0003")

            renamed shouldContainExactly listOf(RenameCategoryCommand(CategoryId("C0003"), CategoryName("식기"), actor))
        }

        test("바꿀 이름이 없거나 비었거나 30자를 넘거나 categoryId 의 형식이 틀리면 400 INVALID_REQUEST 이고 UseCase 를 부르지 않는다") {
            listOf(
                "C0003" to """{}""",
                "C0003" to """{"name":null}""",
                "C0003" to """{"name":"   "}""",
                "C0003" to """{"name":"${"가".repeat(31)}"}""",
                "X1" to """{"name":"식기"}""",
            ).forEach { (categoryId, body) ->
                patch(categoryId, body)
                    .expectStatus()
                    .isBadRequest
                    .expectBody()
                    .jsonPath("$.data")
                    .doesNotExist()
                    .jsonPath("$.error.code")
                    .isEqualTo("INVALID_REQUEST")
            }

            renamed.shouldBeEmpty()
        }

        test("이름 변경 UseCase 의 예외는 F001 §6 의 status 와 코드로 나간다") {
            listOf(
                CategoryNotFoundException("C0003") to (404 to "CATEGORY_NOT_FOUND"),
                CategoryInactiveException("C0003") to (422 to "CATEGORY_INACTIVE"),
                CategoryNameDuplicatedException("식기") to (409 to "CATEGORY_NAME_DUPLICATED"),
            ).forEach { (exception, expected) ->
                failure = exception

                patch("C0003", """{"name":"식기"}""")
                    .expectStatus()
                    .isEqualTo(expected.first)
                    .expectBody()
                    .jsonPath("$.data")
                    .doesNotExist()
                    .jsonPath("$.error.code")
                    .isEqualTo(expected.second)
            }
        }

        test("POST /api/admin/categories/{categoryId}/deactivate 는 본문 없이 200 과 INACTIVE 를 주고, 경로의 분류와 X-User-Id 의 행위자를 커맨드로 넘긴다") {
            deactivate("C0003")
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.error")
                .doesNotExist()
                .jsonPath("$.data.categoryId")
                .isEqualTo("C0003")
                .jsonPath("$.data.status")
                .isEqualTo("INACTIVE")

            deactivated shouldContainExactly listOf(DeactivateCategoryCommand(CategoryId("C0003"), actor))
        }

        test("비활성화할 categoryId 의 형식이 틀리면 400 INVALID_REQUEST 이고 UseCase 를 부르지 않는다") {
            deactivate("X1")
                .expectStatus()
                .isBadRequest
                .expectBody()
                .jsonPath("$.error.code")
                .isEqualTo("INVALID_REQUEST")

            deactivated.shouldBeEmpty()
        }

        test("비활성화 UseCase 의 예외는 F001 §6 의 status 와 코드로 나간다") {
            listOf(
                CategoryNotFoundException("C0003") to (404 to "CATEGORY_NOT_FOUND"),
                CategoryHasActiveChildrenException("C0002") to (409 to "CATEGORY_HAS_ACTIVE_CHILDREN"),
            ).forEach { (exception, expected) ->
                failure = exception

                deactivate("C0002")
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
                post("""{"name":"주방"}""", userId = null),
                patch("C0003", """{"name":"식기"}""", userId = null),
                deactivate("C0003", userId = null),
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
            renamed.shouldBeEmpty()
            deactivated.shouldBeEmpty()
        }

        test("X-User-Id 가 UUID 형식이 아니면 400 INVALID_REQUEST 이고 UseCase 를 부르지 않는다") {
            listOf("user-1", "", "22222222-2222-4222-8222-22222222222").forEach { userId ->
                listOf(
                    post("""{"name":"주방"}""", userId = userId),
                    patch("C0003", """{"name":"식기"}""", userId = userId),
                    deactivate("C0003", userId = userId),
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
            renamed.shouldBeEmpty()
            deactivated.shouldBeEmpty()
        }
    })
