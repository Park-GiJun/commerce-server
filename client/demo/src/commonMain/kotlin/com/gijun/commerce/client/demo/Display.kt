package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.DisplayRules
import com.gijun.commerce.client.contract.DisplayStatus
import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.contract.PromotionPlacement
import com.gijun.commerce.client.core.model.AdminDisplayQuery
import com.gijun.commerce.client.core.model.NewExhibition
import com.gijun.commerce.client.core.model.NewPromotion
import com.gijun.commerce.client.core.rule.DisplayVisibility
import kotlinx.serialization.Serializable

@Serializable
internal data class PromotionRecord(
    val promotionId: String,
    val placement: PromotionPlacement,
    val title: String,
    val startsAt: Long,
    val endsAt: Long,
    val displayOrder: Int,
    val status: DisplayStatus,
    val createdAt: Long,
    val imageUrl: String? = null,
    val linkUrl: String? = null,
    val publishedAt: Long? = null,
    val endedAt: Long? = null,
) {
    fun isVisible(now: Long): Boolean = DisplayVisibility.isVisible(status, startsAt, endsAt, now)
}

@Serializable
internal data class ExhibitionRecord(
    val exhibitionId: String,
    val title: String,
    val description: String,
    val startsAt: Long,
    val endsAt: Long,
    val displayOrder: Int,
    val status: DisplayStatus,
    val createdAt: Long,
    val productIds: List<String>,
    val publishedAt: Long? = null,
    val endedAt: Long? = null,
) {
    fun isVisible(now: Long): Boolean = DisplayVisibility.isVisible(status, startsAt, endsAt, now)
}

internal data class VisiblePromotions(
    val strip: PromotionRecord?,
    val banners: List<PromotionRecord>,
)

internal data class PromotionRecordPage(
    val items: List<PromotionRecord>,
    val nextCursor: String?,
)

internal data class ExhibitionRecordPage(
    val items: List<ExhibitionRecord>,
    val nextCursor: String?,
)

internal fun DemoState.displayableProduct(productId: String): ProductRecord? =
    products.firstOrNull { it.productId == productId && it.status == ProductStatus.PUBLISHED }

internal fun DemoState.createPromotion(
    request: NewPromotion,
    now: Long,
): Change<PromotionRecord> {
    val title = request.title.trim()
    val imageAccepted = request.imageUrl?.let { CommerceRules.isImageUrl(it) } ?: (request.placement != PromotionPlacement.BANNER)
    val linkAccepted = request.linkUrl?.let { DisplayRules.isLinkUrl(it) } ?: true
    val accepted =
        DisplayRules.isTitle(title) &&
            imageAccepted &&
            linkAccepted &&
            DisplayRules.isPeriod(request.startsAtMillis, request.endsAtMillis) &&
            DisplayRules.isDisplayOrder(request.displayOrder)
    if (!accepted) fail(ApiErrorCode.INVALID_REQUEST)
    val (withId, promotionId) = nextUuid()
    val created =
        PromotionRecord(
            promotionId = promotionId,
            placement = request.placement,
            title = title,
            startsAt = request.startsAtMillis,
            endsAt = request.endsAtMillis,
            displayOrder = request.displayOrder,
            status = DisplayStatus.DRAFT,
            createdAt = now,
            imageUrl = request.imageUrl,
            linkUrl = request.linkUrl,
        )
    return Change(withId.copy(promotions = withId.promotions + created), created)
}

internal fun DemoState.findPromotion(promotionId: String): PromotionRecord {
    if (!DisplayRules.isPromotionId(promotionId)) fail(ApiErrorCode.INVALID_REQUEST)
    return promotions.firstOrNull { it.promotionId == promotionId } ?: fail(ApiErrorCode.PROMOTION_NOT_FOUND)
}

internal fun DemoState.publishPromotion(
    promotionId: String,
    now: Long,
): Change<PromotionRecord> {
    val found = findPromotion(promotionId)
    if (!DisplayVisibility.canPublish(found.status)) fail(ApiErrorCode.INVALID_PROMOTION_STATE)
    if (DisplayVisibility.isPeriodEnded(found.endsAt, now)) fail(ApiErrorCode.DISPLAY_PERIOD_ENDED)
    val published = found.copy(status = DisplayStatus.PUBLISHED, publishedAt = now)
    return Change(replacePromotion(published), published)
}

internal fun DemoState.endPromotion(
    promotionId: String,
    now: Long,
): Change<PromotionRecord> {
    val found = findPromotion(promotionId)
    if (!DisplayVisibility.canEnd(found.status)) return Change(this, found)
    val ended = found.copy(status = DisplayStatus.ENDED, endedAt = now)
    return Change(replacePromotion(ended), ended)
}

private fun DemoState.replacePromotion(changed: PromotionRecord): DemoState =
    copy(promotions = promotions.map { if (it.promotionId == changed.promotionId) changed else it })

internal fun DemoState.visiblePromotions(now: Long): VisiblePromotions {
    val visible =
        DisplayVisibility.ordered(promotions.filter { it.isVisible(now) }, { it.displayOrder }, { it.startsAt }, { it.promotionId })
    return VisiblePromotions(
        strip = visible.filter { it.placement == PromotionPlacement.STRIP }.take(DisplayRules.VISIBLE_STRIP_LIMIT).firstOrNull(),
        banners = visible.filter { it.placement == PromotionPlacement.BANNER }.take(DisplayRules.VISIBLE_BANNER_LIMIT),
    )
}

internal fun DemoState.adminPromotionPage(query: AdminDisplayQuery): PromotionRecordPage {
    val page =
        newestFirst(
            rows = promotions.filter { query.status == null || it.status == query.status },
            size = query.size,
            cursor = query.cursor,
            createdAt = { it.createdAt },
            id = { it.promotionId },
            isId = DisplayRules::isPromotionId,
        )
    return PromotionRecordPage(page.first, page.second)
}

internal fun DemoState.createExhibition(
    request: NewExhibition,
    now: Long,
): Change<ExhibitionRecord> {
    val title = request.title.trim()
    val description = request.description.trim()
    val accepted =
        DisplayRules.isTitle(title) &&
            DisplayRules.isDescription(description) &&
            DisplayRules.isPeriod(request.startsAtMillis, request.endsAtMillis) &&
            DisplayRules.isDisplayOrder(request.displayOrder) &&
            DisplayRules.isExhibitionProducts(request.productIds)
    if (!accepted) fail(ApiErrorCode.INVALID_REQUEST)
    if (request.productIds.any { displayableProduct(it) == null }) fail(ApiErrorCode.PRODUCT_NOT_DISPLAYABLE)
    val (withId, exhibitionId) = nextUuid()
    val created =
        ExhibitionRecord(
            exhibitionId = exhibitionId,
            title = title,
            description = description,
            startsAt = request.startsAtMillis,
            endsAt = request.endsAtMillis,
            displayOrder = request.displayOrder,
            status = DisplayStatus.DRAFT,
            createdAt = now,
            productIds = request.productIds,
        )
    return Change(withId.copy(exhibitions = withId.exhibitions + created), created)
}

internal fun DemoState.findExhibition(exhibitionId: String): ExhibitionRecord {
    if (!DisplayRules.isExhibitionId(exhibitionId)) fail(ApiErrorCode.INVALID_REQUEST)
    return exhibitions.firstOrNull { it.exhibitionId == exhibitionId } ?: fail(ApiErrorCode.EXHIBITION_NOT_FOUND)
}

internal fun DemoState.visibleExhibition(
    exhibitionId: String,
    now: Long,
): ExhibitionRecord = findExhibition(exhibitionId).takeIf { it.isVisible(now) } ?: fail(ApiErrorCode.EXHIBITION_NOT_FOUND)

internal fun DemoState.publishExhibition(
    exhibitionId: String,
    now: Long,
): Change<ExhibitionRecord> {
    val found = findExhibition(exhibitionId)
    if (!DisplayVisibility.canPublish(found.status)) fail(ApiErrorCode.INVALID_EXHIBITION_STATE)
    if (DisplayVisibility.isPeriodEnded(found.endsAt, now)) fail(ApiErrorCode.DISPLAY_PERIOD_ENDED)
    val published = found.copy(status = DisplayStatus.PUBLISHED, publishedAt = now)
    return Change(replaceExhibition(published), published)
}

internal fun DemoState.endExhibition(
    exhibitionId: String,
    now: Long,
): Change<ExhibitionRecord> {
    val found = findExhibition(exhibitionId)
    if (!DisplayVisibility.canEnd(found.status)) return Change(this, found)
    val ended = found.copy(status = DisplayStatus.ENDED, endedAt = now)
    return Change(replaceExhibition(ended), ended)
}

private fun DemoState.replaceExhibition(changed: ExhibitionRecord): DemoState =
    copy(exhibitions = exhibitions.map { if (it.exhibitionId == changed.exhibitionId) changed else it })

internal fun DemoState.visibleExhibitions(now: Long): List<ExhibitionRecord> =
    DisplayVisibility
        .ordered(exhibitions.filter { it.isVisible(now) }, { it.displayOrder }, { it.startsAt }, { it.exhibitionId })
        .take(DisplayRules.VISIBLE_EXHIBITION_LIMIT)

internal fun DemoState.exhibitionProducts(
    exhibition: ExhibitionRecord,
    limit: Int = DisplayRules.EXHIBITION_PRODUCTS_MAX,
): List<ProductRecord> = exhibition.productIds.mapNotNull { displayableProduct(it) }.take(limit)

internal fun DemoState.adminExhibitionPage(query: AdminDisplayQuery): ExhibitionRecordPage {
    val page =
        newestFirst(
            rows = exhibitions.filter { query.status == null || it.status == query.status },
            size = query.size,
            cursor = query.cursor,
            createdAt = { it.createdAt },
            id = { it.exhibitionId },
            isId = DisplayRules::isExhibitionId,
        )
    return ExhibitionRecordPage(page.first, page.second)
}
