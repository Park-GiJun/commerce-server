package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category

import com.gijun.commerce.catalog.application.dto.result.AdminCategoryNodeResult
import com.gijun.commerce.catalog.application.port.inbound.GetAdminCategoryTreeUseCase
import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.shared.web.GlobalExceptionHandler
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import org.springframework.test.web.reactive.server.WebTestClient

@DisplayName("분류 관리자 조회 웹 어댑터")
class CategoryAdminQueryWebAdapterTest :
    FunSpec({
        var tree = emptyList<AdminCategoryNodeResult>()
        val getAdminCategoryTree =
            object : GetAdminCategoryTreeUseCase {
                override suspend fun getAdminCategoryTree(): List<AdminCategoryNodeResult> = tree
            }
        val client =
            WebTestClient
                .bindToController(CategoryAdminQueryWebAdapter(getAdminCategoryTree))
                .controllerAdvice(GlobalExceptionHandler())
                .apiVersioning { it.useRequestHeader("X-API-Version").setDefaultVersion("1").addSupportedVersions("1") }
                .build()

        fun node(
            id: String,
            depth: Int,
            parentId: String?,
            name: String,
            status: CategoryStatus = CategoryStatus.ACTIVE,
            children: List<AdminCategoryNodeResult> = emptyList(),
        ) = AdminCategoryNodeResult(CategoryId(id), parentId?.let(::CategoryId), depth, CategoryName(name), status, children)

        test("GET /api/admin/categories 는 비활성을 포함한 분류의 나무를 상태와 함께 준다") {
            tree =
                listOf(
                    node(
                        "C0001",
                        1,
                        null,
                        "주방",
                        children =
                            listOf(
                                node(
                                    "C0002",
                                    2,
                                    "C0001",
                                    "식기",
                                    children = listOf(node("C0003", 3, "C0002", "머그컵", CategoryStatus.INACTIVE)),
                                ),
                            ),
                    ),
                    node("C0004", 1, null, "가전", CategoryStatus.INACTIVE),
                )

            client
                .get()
                .uri("/api/admin/categories")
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
                    top.keys shouldBe setOf("categoryId", "name", "depth", "parentId", "status", "children")
                    top["categoryId"] shouldBe "C0001"
                    top["name"] shouldBe "주방"
                    top["depth"] shouldBe 1
                    top.containsKey("parentId") shouldBe true
                    top["parentId"] shouldBe null
                    top["status"] shouldBe "ACTIVE"
                }.jsonPath("$.data[0].children[0].parentId")
                .isEqualTo("C0001")
                .jsonPath("$.data[0].children[0].children[0].categoryId")
                .isEqualTo("C0003")
                .jsonPath("$.data[0].children[0].children[0].status")
                .isEqualTo("INACTIVE")
                .jsonPath("$.data[0].children[0].children[0].children.length()")
                .isEqualTo(0)
                .jsonPath("$.data[1].status")
                .isEqualTo("INACTIVE")
                .jsonPath("$.data[1].children.length()")
                .isEqualTo(0)
        }

        test("분류가 없으면 빈 배열이다") {
            tree = emptyList()

            client
                .get()
                .uri("/api/admin/categories")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data.length()")
                .isEqualTo(0)
        }

        test("행위자 헤더 없이 받고, 지원하지 않는 버전은 400 이다") {
            client
                .get()
                .uri("/api/admin/categories")
                .header("X-API-Version", "1")
                .exchange()
                .expectStatus()
                .isOk
            client
                .get()
                .uri("/api/admin/categories")
                .header("X-API-Version", "2")
                .exchange()
                .expectStatus()
                .isBadRequest
        }
    })
