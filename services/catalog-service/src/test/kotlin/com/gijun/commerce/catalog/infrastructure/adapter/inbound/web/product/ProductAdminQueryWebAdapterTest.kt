package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product

import com.gijun.commerce.catalog.application.dto.query.ListAdminProductsQuery
import com.gijun.commerce.catalog.application.dto.result.AdminProductPageResult
import com.gijun.commerce.catalog.application.dto.result.AdminProductResult
import com.gijun.commerce.catalog.application.port.inbound.ListAdminProductsUseCase
import com.gijun.commerce.catalog.domain.product.enums.ProductSort
import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.domain.product.service.AdminProductCursorCodec
import com.gijun.commerce.catalog.domain.product.service.ProductCursorCodec
import com.gijun.commerce.catalog.domain.product.vo.AdminProductCursor
import com.gijun.commerce.catalog.domain.product.vo.PageSize
import com.gijun.commerce.catalog.domain.product.vo.ProductCursor
import com.gijun.commerce.catalog.domain.product.vo.ProductName
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.shared.web.GlobalExceptionHandler
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import java.time.Instant
import java.util.Base64
import org.springframework.test.web.reactive.server.WebTestClient

@DisplayName("상품 관리자 조회 웹 어댑터")
class ProductAdminQueryWebAdapterTest :
    FunSpec({
        val createdAt = Instant.parse("2026-12-04T01:02:03.123456Z")
        val publishedAt = Instant.parse("2026-12-05T01:02:03.123456Z")
        val mug =
            AdminProductResult(
                productId = ProductId("P0002"),
                categoryId = CategoryId("C0003"),
                name = ProductName("머그컵"),
                price = Money(12_000),
                imageUrl = ImageUrl("/images/products/mug.webp"),
                status = ProductStatus.PUBLISHED,
                publishedAt = publishedAt,
            )
        val plate =
            mug.copy(
                productId = ProductId("P0001"),
                name = ProductName("접시"),
                imageUrl = null,
                status = ProductStatus.DRAFT,
                publishedAt = null,
            )
        val nextCursor = AdminProductCursor(createdAt, ProductId("P0001"))
        val listed = mutableListOf<ListAdminProductsQuery>()
        var page = AdminProductPageResult(listOf(mug, plate), nextCursor)
        val listAdminProducts =
            object : ListAdminProductsUseCase {
                override suspend fun listAdminProducts(query: ListAdminProductsQuery): AdminProductPageResult {
                    listed += query
                    return page
                }
            }
        val client =
            WebTestClient
                .bindToController(ProductAdminQueryWebAdapter(listAdminProducts))
                .controllerAdvice(GlobalExceptionHandler())
                .apiVersioning { it.useRequestHeader("X-API-Version").setDefaultVersion("1").addSupportedVersions("1") }
                .build()

        fun encoded(plain: String): String = Base64.getUrlEncoder().withoutPadding().encodeToString(plain.toByteArray(Charsets.UTF_8))

        fun expectInvalid(uri: String) {
            client
                .get()
                .uri(uri)
                .exchange()
                .expectStatus()
                .isBadRequest
                .expectBody()
                .jsonPath("$.error.code")
                .isEqualTo("INVALID_REQUEST")
                .jsonPath("$.data")
                .doesNotExist()
        }

        beforeTest {
            listed.clear()
            page = AdminProductPageResult(listOf(mug, plate), nextCursor)
        }

        test("GET /api/admin/products 는 items 와 nextCursor 를 주고 행에 status · categoryId · imageUrl 이 있다") {
            client
                .get()
                .uri("/api/admin/products")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.error")
                .doesNotExist()
                .jsonPath("$.data.items.length()")
                .isEqualTo(2)
                .jsonPath("$.data.items[0]")
                .value<Map<String, Any?>> { row ->
                    row.keys shouldBe setOf("productId", "categoryId", "name", "price", "imageUrl", "status", "publishedAt")
                    row["productId"] shouldBe "P0002"
                    row["categoryId"] shouldBe "C0003"
                    row["name"] shouldBe "머그컵"
                    row["price"] shouldBe 12_000
                    row["imageUrl"] shouldBe "/images/products/mug.webp"
                    row["status"] shouldBe "PUBLISHED"
                    row["publishedAt"] shouldBe "2026-12-05T01:02:03.123456Z"
                }.jsonPath("$.data.items[1]")
                .value<Map<String, Any?>> { row ->
                    row["status"] shouldBe "DRAFT"
                    row.containsKey("imageUrl") shouldBe true
                    row["imageUrl"] shouldBe null
                    row.containsKey("publishedAt") shouldBe true
                    row["publishedAt"] shouldBe null
                }.jsonPath("$.data.nextCursor")
                .isEqualTo(AdminProductCursorCodec.encode(nextCursor))

            listed.single() shouldBe ListAdminProductsQuery()
            listed.single().size shouldBe PageSize(20)
        }

        test("마지막 페이지는 nextCursor 가 null 이다") {
            page = AdminProductPageResult(emptyList(), null)

            client
                .get()
                .uri("/api/admin/products")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data.items.length()")
                .isEqualTo(0)
                .jsonPath("$.data")
                .value<Map<String, Any?>> { data ->
                    data.containsKey("nextCursor") shouldBe true
                    data["nextCursor"] shouldBe null
                }
        }

        test("쿼리 문자열을 값 타입으로 바꿔 넘긴다") {
            client
                .get()
                .uri { builder ->
                    builder
                        .path("/api/admin/products")
                        .queryParam("status", "DRAFT")
                        .queryParam("size", "50")
                        .queryParam("cursor", AdminProductCursorCodec.encode(nextCursor))
                        .build()
                }.exchange()
                .expectStatus()
                .isOk
            client
                .get()
                .uri("/api/admin/products?status=PUBLISHED&size=1")
                .exchange()
                .expectStatus()
                .isOk

            listed shouldBe
                listOf(
                    ListAdminProductsQuery(ProductStatus.DRAFT, PageSize(50), nextCursor),
                    ListAdminProductsQuery(ProductStatus.PUBLISHED, PageSize(1), null),
                )
        }

        test("커서는 등록 시각을 마이크로초까지 그대로 왕복한다") {
            AdminProductCursorCodec.decode(AdminProductCursorCodec.encode(nextCursor)) shouldBe nextCursor
        }

        test("틀린 status · size · cursor 는 400 INVALID_REQUEST 이고 유스케이스를 부르지 않는다") {
            val publicCursor = ProductCursorCodec.encode(ProductCursor.Latest(publishedAt, ProductId("P0001")))
            listOf(
                "/api/admin/products?status=ARCHIVED",
                "/api/admin/products?status=draft",
                "/api/admin/products?status=",
                "/api/admin/products?size=0",
                "/api/admin/products?size=51",
                "/api/admin/products?size=-1",
                "/api/admin/products?size=abc",
                "/api/admin/products?size=",
                "/api/admin/products?cursor=not-a-cursor",
                "/api/admin/products?cursor=",
                "/api/admin/products?cursor=$publicCursor",
                "/api/admin/products?cursor=" + encoded("CREATED|yesterday|P0001"),
                "/api/admin/products?cursor=" + encoded("CREATED|2026-12-04T01:02:03Z|mug"),
                "/api/admin/products?cursor=" + encoded("CREATED|2026-12-04T01:02:03Z"),
                "/api/admin/products?cursor=" + encoded("CREATED|2026-12-04T01:02:03Z|P0001|more"),
            ).forEach(::expectInvalid)

            listed.shouldBeEmpty()
        }

        test("공개 목록의 쿼리(categoryId · q · sort)는 받지 않아 넘기지 않는다") {
            client
                .get()
                .uri("/api/admin/products?categoryId=C0001&q=mug&sort=${ProductSort.PRICE_ASC}")
                .exchange()
                .expectStatus()
                .isOk

            listed.single() shouldBe ListAdminProductsQuery()
        }

        test("행위자 헤더 없이 받고, 지원하지 않는 버전은 400 이다") {
            client
                .get()
                .uri("/api/admin/products")
                .exchange()
                .expectStatus()
                .isOk
            client
                .get()
                .uri("/api/admin/products")
                .header("X-API-Version", "2")
                .exchange()
                .expectStatus()
                .isBadRequest
        }
    })
