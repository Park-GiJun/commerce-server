package com.gijun.commerce.display.infrastructure.adapter.outbound.persistence

import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.promotion.enums.PromotionPlacement
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.exhibition.ExhibitionProductTable
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.exhibition.ExhibitionTable
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.productcopy.ProductCopyTable
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.promotion.PromotionTable
import com.gijun.commerce.shared.testing.TestDatabase
import java.time.Instant
import org.jetbrains.exposed.v1.r2dbc.insert

object DisplayFixtures {
    const val ADMIN = "0b9f4c1e-6f0a-4a57-9d55-1c2f3a4b5c6d"
    const val EDITOR = "22222222-2222-4222-8222-222222222222"
    val CREATED_AT: Instant = Instant.parse("2026-12-01T00:00:00Z")
    val STARTS_AT: Instant = Instant.parse("2026-12-10T00:00:00Z")
    val ENDS_AT: Instant = Instant.parse("2026-12-20T00:00:00Z")
    val PUBLISHED_AT: Instant = Instant.parse("2026-12-02T00:00:00Z")
    val ENDED_AT: Instant = Instant.parse("2026-12-15T00:00:00Z")

    fun id(number: Int): String = "00000000-0000-4000-8000-%012d".format(number)

    suspend fun TestDatabase.insertPromotion(
        promotionId: String = id(1),
        placement: PromotionPlacement = PromotionPlacement.BANNER,
        title: String = "방송 시작 세트",
        imageUrl: String? = "/images/banners/stream.webp",
        linkUrl: String? = null,
        startsAt: Instant = STARTS_AT,
        endsAt: Instant = ENDS_AT,
        displayOrder: Int = 0,
        status: DisplayStatus = DisplayStatus.DRAFT,
        createdAt: Instant = CREATED_AT,
    ) {
        transactions.write {
            PromotionTable.insert {
                it[PromotionTable.promotionId] = promotionId
                it[PromotionTable.placement] = placement
                it[PromotionTable.title] = title
                it[PromotionTable.imageUrl] = imageUrl
                it[PromotionTable.linkUrl] = linkUrl
                it[PromotionTable.startsAt] = startsAt
                it[PromotionTable.endsAt] = endsAt
                it[PromotionTable.displayOrder] = displayOrder.toShort()
                it[PromotionTable.status] = status
                it[PromotionTable.createdAt] = createdAt
                it[createdBy] = ADMIN
                it[updatedAt] = createdAt
                it[updatedBy] = ADMIN
                it[publishedAt] = if (status == DisplayStatus.PUBLISHED) createdAt else null
                it[endedAt] = if (status == DisplayStatus.ENDED) createdAt else null
            }
        }
    }

    suspend fun TestDatabase.insertExhibition(
        exhibitionId: String = id(1),
        title: String = "방송 시작 세트",
        description: String = "마이크부터 조명까지",
        startsAt: Instant = STARTS_AT,
        endsAt: Instant = ENDS_AT,
        displayOrder: Int = 0,
        status: DisplayStatus = DisplayStatus.DRAFT,
        createdAt: Instant = CREATED_AT,
        productIds: List<String> = emptyList(),
    ) {
        transactions.write {
            ExhibitionTable.insert {
                it[ExhibitionTable.exhibitionId] = exhibitionId
                it[ExhibitionTable.title] = title
                it[ExhibitionTable.description] = description
                it[ExhibitionTable.startsAt] = startsAt
                it[ExhibitionTable.endsAt] = endsAt
                it[ExhibitionTable.displayOrder] = displayOrder.toShort()
                it[ExhibitionTable.status] = status
                it[ExhibitionTable.createdAt] = createdAt
                it[createdBy] = ADMIN
                it[updatedAt] = createdAt
                it[updatedBy] = ADMIN
                it[publishedAt] = if (status == DisplayStatus.PUBLISHED) createdAt else null
                it[endedAt] = if (status == DisplayStatus.ENDED) createdAt else null
            }
            productIds.forEachIndexed { index, productId ->
                ExhibitionProductTable.insert {
                    it[ExhibitionProductTable.exhibitionId] = exhibitionId
                    it[position] = (index + 1).toShort()
                    it[ExhibitionProductTable.productId] = productId
                }
            }
        }
    }

    suspend fun TestDatabase.insertProductCopy(
        productId: String,
        name: String = "상품 $productId",
        price: Long = 10_000,
        categoryId: String? = "C0003",
        imageUrl: String? = null,
        publishedAt: Instant = CREATED_AT,
    ) {
        transactions.write {
            ProductCopyTable.insert {
                it[ProductCopyTable.productId] = productId
                it[ProductCopyTable.categoryId] = categoryId
                it[ProductCopyTable.name] = name
                it[ProductCopyTable.price] = price
                it[ProductCopyTable.imageUrl] = imageUrl
                it[ProductCopyTable.publishedAt] = publishedAt
            }
        }
    }
}
