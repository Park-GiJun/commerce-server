package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category

import com.gijun.commerce.catalog.application.dto.result.CategoryNodeResult
import com.gijun.commerce.catalog.application.port.inbound.GetCategoryTreeUseCase
import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.shared.web.GlobalExceptionHandler
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import org.springframework.test.web.reactive.server.WebTestClient

@DisplayName("분류 조회 웹 어댑터")
class CategoryQueryWebAdapterTest :
    FunSpec({
        var tree = emptyList<CategoryNodeResult>()
        val getCategoryTree =
            object : GetCategoryTreeUseCase {
                override suspend fun getCategoryTree(): List<CategoryNodeResult> = tree
            }
        val client =
            WebTestClient
                .bindToController(CategoryQueryWebAdapter(getCategoryTree))
                .controllerAdvice(GlobalExceptionHandler())
                .apiVersioning { it.useRequestHeader("X-API-Version").setDefaultVersion("1").addSupportedVersions("1") }
                .build()

        fun node(
            id: String,
            depth: Int,
            parentId: String?,
            name: String,
            children: List<CategoryNodeResult> = emptyList(),
        ) = CategoryNodeResult(CategoryId(id), parentId?.let(::CategoryId), depth, CategoryName(name), children)

        test("GET /api/categories 는 활성 분류의 나무를 F001 §6 의 모양으로 준다") {
            tree =
                listOf(
                    node("C0001", 1, null, "주방", listOf(node("C0002", 2, "C0001", "식기", listOf(node("C0003", 3, "C0002", "머그컵"))))),
                    node("C0004", 1, null, "가전"),
                )

            client
                .get()
                .uri("/api/categories")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.error")
                .doesNotExist()
                .jsonPath("$.data.length()")
                .isEqualTo(2)
                .jsonPath("$.data[0]")
                .value<Map<String, Any?>> { top ->
                    top.keys shouldBe setOf("categoryId", "name", "depth", "parentId", "children")
                    top["categoryId"] shouldBe "C0001"
                    top["name"] shouldBe "주방"
                    top["depth"] shouldBe 1
                    top.containsKey("parentId") shouldBe true
                    top["parentId"] shouldBe null
                }.jsonPath("$.data[0].children[0].categoryId")
                .isEqualTo("C0002")
                .jsonPath("$.data[0].children[0].parentId")
                .isEqualTo("C0001")
                .jsonPath("$.data[0].children[0].children[0].name")
                .isEqualTo("머그컵")
                .jsonPath("$.data[0].children[0].children[0].depth")
                .isEqualTo(3)
                .jsonPath("$.data[0].children[0].children[0].children.length()")
                .isEqualTo(0)
                .jsonPath("$.data[1].children.length()")
                .isEqualTo(0)
        }

        test("분류가 없으면 빈 배열이다") {
            tree = emptyList()

            client
                .get()
                .uri("/api/categories")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data.length()")
                .isEqualTo(0)
        }

        test("X-API-Version 1 을 받고, 지원하지 않는 버전은 400 이다") {
            client
                .get()
                .uri("/api/categories")
                .header("X-API-Version", "1")
                .exchange()
                .expectStatus()
                .isOk
            client
                .get()
                .uri("/api/categories")
                .header("X-API-Version", "2")
                .exchange()
                .expectStatus()
                .isBadRequest
        }
    })
