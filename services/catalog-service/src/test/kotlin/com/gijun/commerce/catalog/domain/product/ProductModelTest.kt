package com.gijun.commerce.catalog.domain.product

import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.category.exception.CategoryInactiveException
import com.gijun.commerce.catalog.domain.category.exception.CategoryNotLeafException
import com.gijun.commerce.catalog.domain.category.model.CategoryModel
import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.domain.product.model.ProductModel
import com.gijun.commerce.catalog.domain.product.vo.ProductDescription
import com.gijun.commerce.catalog.domain.product.vo.ProductName
import com.gijun.commerce.catalog.shared.domain.exception.CatalogErrorCode
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Instant

@DisplayName("상품 모델")
class ProductModelTest :
    FunSpec({
        val categoryCreatedAt = Instant.parse("2026-12-04T00:00:00Z")
        val createdAt = Instant.parse("2026-12-04T01:00:00Z")

        fun category(
            depth: Int = CategoryModel.LEAF_DEPTH,
            active: Boolean = true,
        ) = CategoryModel(
            categoryId = CategoryId("C000$depth"),
            parentId = if (depth == CategoryModel.ROOT_DEPTH) null else CategoryId("C000${depth - 1}"),
            depth = depth,
            name = CategoryName("분류 $depth"),
            status = if (active) CategoryStatus.ACTIVE else CategoryStatus.INACTIVE,
            createdAt = categoryCreatedAt,
            deactivatedAt = if (active) null else categoryCreatedAt.plusSeconds(60),
        )

        fun create(
            category: CategoryModel,
            imageUrl: ImageUrl? = ImageUrl("/images/mug.webp"),
        ) = ProductModel.create(
            productId = ProductId("P0001"),
            category = category,
            name = ProductName("흰 머그컵"),
            description = ProductDescription("350ml"),
            price = Money(12_000),
            imageUrl = imageUrl,
            createdAt = createdAt,
        )

        test("활성 소분류에 등록하면 그 분류에 붙은 DRAFT 상품이고 공개 시각이 없다") {
            val product = create(category())

            product shouldBe
                ProductModel(
                    productId = ProductId("P0001"),
                    categoryId = CategoryId("C0003"),
                    name = ProductName("흰 머그컵"),
                    description = ProductDescription("350ml"),
                    price = Money(12_000),
                    imageUrl = ImageUrl("/images/mug.webp"),
                    status = ProductStatus.DRAFT,
                    createdAt = createdAt,
                    publishedAt = null,
                )
            product.isPublished shouldBe false
        }

        test("대표 이미지 없이 등록할 수 있다") {
            create(category(), imageUrl = null).imageUrl shouldBe null
        }

        test("소분류가 비활성이면 CATEGORY_INACTIVE 의 CategoryInactiveException 이다") {
            shouldThrow<CategoryInactiveException> { create(category(active = false)) }.errorCode shouldBe
                CatalogErrorCode.CATEGORY_INACTIVE
        }

        test("대분류 · 중분류에 등록하려 하면 CATEGORY_NOT_LEAF 의 CategoryNotLeafException 이다") {
            listOf(1, 2).forEach { depth ->
                shouldThrow<CategoryNotLeafException> { create(category(depth = depth)) }.errorCode shouldBe
                    CatalogErrorCode.CATEGORY_NOT_LEAF
            }
        }

        test("비활성이면서 소분류가 아니면 CategoryInactiveException 이 먼저다") {
            listOf(1, 2).forEach { depth ->
                shouldThrow<CategoryInactiveException> { create(category(depth = depth, active = false)) }
            }
        }
    })
