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
import com.gijun.commerce.contracts.vo.UserId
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
        val categoryActor = UserId("11111111-1111-4111-8111-111111111111")
        val actor = UserId("22222222-2222-4222-8222-222222222222")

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
            createdBy = categoryActor,
            updatedAt = if (active) categoryCreatedAt else categoryCreatedAt.plusSeconds(60),
            updatedBy = categoryActor,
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
            createdBy = actor,
        )

        test("활성 소분류에 등록하면 그 분류에 붙은 DRAFT 상품이고 공개 시각이 없으며, 고친 시각 · 행위자는 등록한 시각 · 행위자와 같다") {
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
                    createdBy = actor,
                    updatedAt = createdAt,
                    updatedBy = actor,
                    publishedAt = null,
                )
            product.isPublished shouldBe false
        }

        test("고친 시각이 등록 시각보다 이른 상품은 만들 수 없다") {
            shouldThrow<IllegalArgumentException> { create(category()).copy(updatedAt = createdAt.minusSeconds(1)) }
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

        val publishedAt = createdAt.plusSeconds(600)
        val publisher = UserId("33333333-3333-4333-8333-333333333333")

        test("DRAFT 상품을 공개하면 PUBLISHED 이고 공개 시각과 고친 시각이 같으며 고친 행위자는 공개한 사람이다. 나머지는 그대로다") {
            val draft = create(category())

            val published = draft.publish(category(), publishedAt, publisher)

            published shouldBe
                draft.copy(
                    status = ProductStatus.PUBLISHED,
                    updatedAt = publishedAt,
                    updatedBy = publisher,
                    publishedAt = publishedAt,
                )
            published.isPublished shouldBe true
            published.createdAt shouldBe createdAt
            published.createdBy shouldBe actor
        }

        test("이미 공개된 상품을 다시 공개하면 아무것도 바뀌지 않는다. 분류가 비활성이 됐어도 같다") {
            val published = create(category()).publish(category(), publishedAt, publisher)

            published.publish(category(), publishedAt.plusSeconds(60), actor) shouldBe published
            published.publish(category(active = false), publishedAt.plusSeconds(60), actor) shouldBe published
        }

        test("분류가 비활성이면 공개는 CATEGORY_INACTIVE 의 CategoryInactiveException 이다") {
            shouldThrow<CategoryInactiveException> { create(category()).publish(category(active = false), publishedAt, publisher) }
                .errorCode shouldBe CatalogErrorCode.CATEGORY_INACTIVE
        }

        test("그 상품의 분류가 아닌 분류로는 공개할 수 없다") {
            val other = category().copy(categoryId = CategoryId("C0009"))

            shouldThrow<IllegalArgumentException> { create(category()).publish(other, publishedAt, publisher) }
        }

        test("등록 시각보다 이른 시각으로는 공개할 수 없다") {
            shouldThrow<IllegalArgumentException> { create(category()).publish(category(), createdAt.minusSeconds(1), publisher) }
        }
    })
