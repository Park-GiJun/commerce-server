package com.gijun.commerce.display.domain

import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.display.domain.display.vo.DisplayOrder
import com.gijun.commerce.display.domain.display.vo.DisplayPeriod
import com.gijun.commerce.display.domain.display.vo.LinkUrl
import com.gijun.commerce.display.domain.exhibition.model.ExhibitionModel
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionDescription
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionId
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionProducts
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionTitle
import com.gijun.commerce.display.domain.productcopy.model.ProductCopyModel
import com.gijun.commerce.display.domain.promotion.enums.PromotionPlacement
import com.gijun.commerce.display.domain.promotion.model.PromotionModel
import com.gijun.commerce.display.domain.promotion.vo.PromotionId
import com.gijun.commerce.display.domain.promotion.vo.PromotionTitle
import java.time.Instant

object DisplayModelFixtures {
    val ACTOR = UserId("22222222-2222-4222-8222-222222222222")
    val OTHER = UserId("33333333-3333-4333-8333-333333333333")
    val CREATED_AT: Instant = Instant.parse("2026-12-01T00:00:00Z")
    val STARTS_AT: Instant = Instant.parse("2026-12-10T00:00:00Z")
    val ENDS_AT: Instant = Instant.parse("2026-12-20T00:00:00Z")
    val DURING: Instant = Instant.parse("2026-12-12T00:00:00Z")
    val PERIOD = DisplayPeriod(STARTS_AT, ENDS_AT)

    fun uuid(number: Int): String = "00000000-0000-4000-8000-%012d".format(number)

    fun draftPromotion(
        number: Int = 1,
        placement: PromotionPlacement = PromotionPlacement.BANNER,
        imageUrl: String? = "/images/banners/stream.webp",
        linkUrl: String? = null,
        period: DisplayPeriod = PERIOD,
    ): PromotionModel =
        PromotionModel.create(
            promotionId = PromotionId(uuid(number)),
            placement = placement,
            title = PromotionTitle("방송 시작 세트"),
            imageUrl = imageUrl?.let(::ImageUrl),
            linkUrl = linkUrl?.let(::LinkUrl),
            period = period,
            displayOrder = DisplayOrder(3),
            createdAt = CREATED_AT,
            createdBy = ACTOR,
        )

    fun draftExhibition(
        number: Int = 1,
        productIds: List<String> = listOf("P0002", "P0001"),
        period: DisplayPeriod = PERIOD,
    ): ExhibitionModel =
        ExhibitionModel.create(
            exhibitionId = ExhibitionId(uuid(number)),
            title = ExhibitionTitle("방송 시작 세트"),
            description = ExhibitionDescription("마이크부터 조명까지"),
            period = period,
            displayOrder = DisplayOrder(3),
            products = ExhibitionProducts(productIds.map(::ProductId)),
            createdAt = CREATED_AT,
            createdBy = ACTOR,
        )

    fun productCopy(
        productId: String,
        price: Long = 10_000,
    ): ProductCopyModel =
        ProductCopyModel(
            productId = ProductId(productId),
            categoryId = CategoryId("C0003"),
            name = "상품 $productId",
            price = Money(price),
            imageUrl = ImageUrl("/images/products/$productId.webp"),
            publishedAt = CREATED_AT,
        )
}
