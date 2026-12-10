package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product

import com.gijun.commerce.catalog.application.dto.query.GetProductQuery
import com.gijun.commerce.catalog.application.dto.query.SearchProductsQuery
import com.gijun.commerce.catalog.application.dto.result.ProductPageResult
import com.gijun.commerce.catalog.application.dto.result.ProductResult
import com.gijun.commerce.catalog.application.port.inbound.GetProductUseCase
import com.gijun.commerce.catalog.application.port.inbound.SearchProductsUseCase
import com.gijun.commerce.catalog.domain.category.exception.CategoryNotFoundException
import com.gijun.commerce.catalog.domain.product.enums.ProductSort
import com.gijun.commerce.catalog.domain.product.exception.ProductNotFoundException
import com.gijun.commerce.catalog.domain.product.service.ProductCursorCodec
import com.gijun.commerce.catalog.domain.product.vo.PageSize
import com.gijun.commerce.catalog.domain.product.vo.ProductCursor
import com.gijun.commerce.catalog.domain.product.vo.ProductDescription
import com.gijun.commerce.catalog.domain.product.vo.ProductName
import com.gijun.commerce.catalog.domain.product.vo.SearchKeyword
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
import org.springframework.test.web.reactive.server.WebTestClient

@DisplayName("상품 조회 웹 어댑터")
class ProductQueryWebAdapterTest :
    FunSpec({
        val publishedAt = Instant.parse("2026-12-05T01:02:03.123456Z")
        val mug =
            ProductResult(
                productId = ProductId("P0001"),
                categoryId = CategoryId("C0003"),
                name = ProductName("머그컵"),
                description = ProductDescription("350ml 세라믹"),
                price = Money(12_000),
                imageUrl = ImageUrl("/images/products/mug.webp"),
                publishedAt = publishedAt,
            )
        val plate = mug.copy(productId = ProductId("P0002"), name = ProductName("접시"), imageUrl = null)
        val nextCursor = ProductCursor.Latest(publishedAt, ProductId("P0002"))
        val searched = mutableListOf<SearchProductsQuery>()
        val asked = mutableListOf<GetProductQuery>()
        var page = ProductPageResult(listOf(mug, plate), nextCursor)
        val searchProducts =
            object : SearchProductsUseCase {
                override suspend fun searchProducts(query: SearchProductsQuery): ProductPageResult {
                    searched += query
                    if (query.categoryId == CategoryId("C0404")) throw CategoryNotFoundException("C0404")
                    return page
                }
            }
        val getProduct =
            object : GetProductUseCase {
                override suspend fun getProduct(query: GetProductQuery): ProductResult {
                    asked += query
                    return if (query.productId == mug.productId) mug else throw ProductNotFoundException(query.productId.value)
                }
            }
        val client =
            WebTestClient
                .bindToController(ProductQueryWebAdapter(searchProducts, getProduct))
                .controllerAdvice(GlobalExceptionHandler())
                .apiVersioning { it.useRequestHeader("X-API-Version").setDefaultVersion("1").addSupportedVersions("1") }
                .build()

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
            searched.clear()
            asked.clear()
            page = ProductPageResult(listOf(mug, plate), nextCursor)
        }

        test("GET /api/products 는 items 와 nextCursor 를 F001 §6 의 모양으로 준다") {
            client
                .get()
                .uri("/api/products")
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
                    row.keys shouldBe setOf("productId", "categoryId", "name", "price", "imageUrl", "publishedAt")
                    row["productId"] shouldBe "P0001"
                    row["categoryId"] shouldBe "C0003"
                    row["name"] shouldBe "머그컵"
                    row["price"] shouldBe 12_000
                    row["imageUrl"] shouldBe "/images/products/mug.webp"
                    row["publishedAt"] shouldBe "2026-12-05T01:02:03.123456Z"
                }.jsonPath("$.data.items[1]")
                .value<Map<String, Any?>> { row ->
                    row.containsKey("imageUrl") shouldBe true
                    row["imageUrl"] shouldBe null
                }.jsonPath("$.data.nextCursor")
                .isEqualTo(ProductCursorCodec.encode(nextCursor))

            searched.single() shouldBe SearchProductsQuery()
        }

        test("마지막 페이지는 nextCursor 가 null 이다") {
            page = ProductPageResult(emptyList(), null)

            client
                .get()
                .uri("/api/products")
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
            val cursor = ProductCursor.Price(ProductSort.PRICE_ASC, Money(7_000), ProductId("P0009"))

            client
                .get()
                .uri { builder ->
                    builder
                        .path("/api/products")
                        .queryParam("categoryId", "C0001")
                        .queryParam("q", "  머그컵 ")
                        .queryParam("sort", "PRICE_ASC")
                        .queryParam("size", "5")
                        .queryParam("cursor", ProductCursorCodec.encode(cursor))
                        .build()
                }.exchange()
                .expectStatus()
                .isOk

            searched.single() shouldBe
                SearchProductsQuery(CategoryId("C0001"), SearchKeyword("머그컵"), ProductSort.PRICE_ASC, PageSize(5), cursor)
        }

        test("공백뿐인 q 는 보내지 않은 것과 같다") {
            client
                .get()
                .uri { it.path("/api/products").queryParam("q", "   ").build() }
                .exchange()
                .expectStatus()
                .isOk

            searched.single().keyword shouldBe null
        }

        test("틀린 sort · size · q · cursor · categoryId 는 400 INVALID_REQUEST 이고 유스케이스를 부르지 않는다") {
            val latestCursor = ProductCursorCodec.encode(nextCursor)
            listOf(
                "/api/products?sort=NEWEST",
                "/api/products?sort=latest",
                "/api/products?sort=",
                "/api/products?size=0",
                "/api/products?size=51",
                "/api/products?size=abc",
                "/api/products?size=",
                "/api/products?q=" + "a".repeat(51),
                "/api/products?cursor=not-a-cursor",
                "/api/products?cursor=",
                "/api/products?sort=PRICE_ASC&cursor=$latestCursor",
                "/api/products?categoryId=X0001",
                "/api/products?categoryId=",
            ).forEach(::expectInvalid)

            searched.shouldBeEmpty()
        }

        test("없거나 비활성인 분류로 거르면 404 CATEGORY_NOT_FOUND 다") {
            client
                .get()
                .uri("/api/products?categoryId=C0404")
                .exchange()
                .expectStatus()
                .isNotFound
                .expectBody()
                .jsonPath("$.error.code")
                .isEqualTo("CATEGORY_NOT_FOUND")
        }

        test("GET /api/products/{productId} 는 설명이 든 상품 하나를 준다") {
            client
                .get()
                .uri("/api/products/P0001")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data")
                .value<Map<String, Any?>> { data ->
                    data.keys shouldBe setOf("productId", "categoryId", "name", "description", "price", "imageUrl", "publishedAt")
                    data["productId"] shouldBe "P0001"
                    data["description"] shouldBe "350ml 세라믹"
                    data["price"] shouldBe 12_000
                    data["publishedAt"] shouldBe "2026-12-05T01:02:03.123456Z"
                }

            asked.single() shouldBe GetProductQuery(ProductId("P0001"))
        }

        test("없는 상품은 404 PRODUCT_NOT_FOUND 다") {
            client
                .get()
                .uri("/api/products/P0404")
                .exchange()
                .expectStatus()
                .isNotFound
                .expectBody()
                .jsonPath("$.error.code")
                .isEqualTo("PRODUCT_NOT_FOUND")
        }

        test("형식이 틀린 상품 번호는 400 INVALID_REQUEST 다") {
            expectInvalid("/api/products/mug")
            asked.shouldBeEmpty()
        }
    })
