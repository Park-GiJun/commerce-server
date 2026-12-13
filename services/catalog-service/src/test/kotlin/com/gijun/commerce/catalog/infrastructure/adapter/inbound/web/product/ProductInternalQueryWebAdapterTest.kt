package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product

import com.gijun.commerce.catalog.application.dto.query.ListInternalProductsQuery
import com.gijun.commerce.catalog.application.dto.result.InternalProductPageResult
import com.gijun.commerce.catalog.application.dto.result.InternalProductResult
import com.gijun.commerce.catalog.application.port.inbound.ListInternalProductsUseCase
import com.gijun.commerce.catalog.domain.product.enums.ProductSort
import com.gijun.commerce.catalog.domain.product.service.ProductCursorCodec
import com.gijun.commerce.catalog.domain.product.service.PublishedProductCursorCodec
import com.gijun.commerce.catalog.domain.product.vo.PageSize
import com.gijun.commerce.catalog.domain.product.vo.ProductCursor
import com.gijun.commerce.catalog.domain.product.vo.ProductName
import com.gijun.commerce.catalog.domain.product.vo.PublishedProductCursor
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

@DisplayName("상품 내부 조회 웹 어댑터")
class ProductInternalQueryWebAdapterTest :
    FunSpec({
        val publishedAt = Instant.parse("2026-12-05T01:02:03.123456Z")
        val mug =
            InternalProductResult(
                productId = ProductId("P0001"),
                categoryId = CategoryId("C0003"),
                name = ProductName("머그컵"),
                price = Money(12_000),
                imageUrl = ImageUrl("/images/products/mug.webp"),
                publishedAt = publishedAt,
            )
        val plate = mug.copy(productId = ProductId("P0002"), name = ProductName("접시"), imageUrl = null)
        val nextCursor = PublishedProductCursor(publishedAt, ProductId("P0002"))
        val asked = mutableListOf<ListInternalProductsQuery>()
        var page = InternalProductPageResult(listOf(mug, plate), nextCursor)
        val listInternalProducts =
            object : ListInternalProductsUseCase {
                override suspend fun listInternalProducts(query: ListInternalProductsQuery): InternalProductPageResult {
                    asked += query
                    return page
                }
            }
        val client =
            WebTestClient
                .bindToController(ProductInternalQueryWebAdapter(listInternalProducts))
                .controllerAdvice(GlobalExceptionHandler())
                .apiVersioning { it.useRequestHeader("X-API-Version").setDefaultVersion("1").addSupportedVersions("1") }
                .build()

        beforeTest {
            asked.clear()
            page = InternalProductPageResult(listOf(mug, plate), nextCursor)
        }

        test("조건 없이 부르면 기본 크기로 묻고 사본에 필요한 여섯 필드와 다음 커서를 준다") {
            client
                .get()
                .uri("/internal/products")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data.items.length()")
                .isEqualTo(2)
                .jsonPath("$.data.items[0].productId")
                .isEqualTo("P0001")
                .jsonPath("$.data.items[0].categoryId")
                .isEqualTo("C0003")
                .jsonPath("$.data.items[0].name")
                .isEqualTo("머그컵")
                .jsonPath("$.data.items[0].price")
                .isEqualTo(12_000)
                .jsonPath("$.data.items[0].imageUrl")
                .isEqualTo("/images/products/mug.webp")
                .jsonPath("$.data.items[0].publishedAt")
                .isEqualTo(publishedAt.toString())
                .jsonPath("$.data.items[0].description")
                .doesNotExist()
                .jsonPath("$.data.items[0].status")
                .doesNotExist()
                .jsonPath("$.data.items[1].imageUrl")
                .doesNotExist()
                .jsonPath("$.data.nextCursor")
                .isEqualTo(PublishedProductCursorCodec.encode(nextCursor))

            asked.single() shouldBe ListInternalProductsQuery()
        }

        test("마지막 페이지는 다음 커서가 없다") {
            page = InternalProductPageResult(listOf(mug), null)

            client
                .get()
                .uri("/internal/products")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data.nextCursor")
                .doesNotExist()
        }

        test("크기와 커서가 조회 조건으로 넘어간다") {
            client
                .get()
                .uri("/internal/products?size=50&cursor={cursor}", PublishedProductCursorCodec.encode(nextCursor))
                .exchange()
                .expectStatus()
                .isOk

            asked.single() shouldBe ListInternalProductsQuery(PageSize(50), nextCursor)
        }

        test("틀린 크기 · 풀 수 없는 커서 · 공개 목록의 커서는 400 INVALID_REQUEST 이고 유스케이스를 부르지 않는다") {
            val latest = ProductCursorCodec.encode(ProductCursor.Latest(publishedAt, ProductId("P0002")))
            ProductCursorCodec.decode(latest, ProductSort.LATEST).productId shouldBe ProductId("P0002")

            listOf("size=0", "size=51", "size=many", "cursor=opaque", "cursor=$latest").forEach { bad ->
                client
                    .get()
                    .uri("/internal/products?$bad")
                    .exchange()
                    .expectStatus()
                    .isBadRequest
                    .expectBody()
                    .jsonPath("$.error.code")
                    .isEqualTo("INVALID_REQUEST")
            }

            asked.shouldBeEmpty()
        }
    })
