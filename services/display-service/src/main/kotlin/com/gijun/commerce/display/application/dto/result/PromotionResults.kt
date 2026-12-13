package com.gijun.commerce.display.application.dto.result

import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.vo.AdminDisplayCursor
import com.gijun.commerce.display.domain.display.vo.DisplayOrder
import com.gijun.commerce.display.domain.display.vo.DisplayPeriod
import com.gijun.commerce.display.domain.display.vo.LinkUrl
import com.gijun.commerce.display.domain.display.vo.PageSize
import com.gijun.commerce.display.domain.promotion.enums.PromotionPlacement
import com.gijun.commerce.display.domain.promotion.model.PromotionModel
import com.gijun.commerce.display.domain.promotion.vo.PromotionId
import com.gijun.commerce.display.domain.promotion.vo.PromotionTitle
import java.time.Instant

data class PromotionResult(
    val promotionId: PromotionId,
    val title: PromotionTitle,
    val imageUrl: ImageUrl?,
    val linkUrl: LinkUrl?,
    val period: DisplayPeriod,
) {
    companion object {
        fun from(model: PromotionModel): PromotionResult =
            PromotionResult(model.promotionId, model.title, model.imageUrl, model.linkUrl, model.period)
    }
}

data class VisiblePromotionsResult(
    val strip: PromotionResult?,
    val banners: List<PromotionResult>,
)

data class AdminPromotionResult(
    val promotionId: PromotionId,
    val placement: PromotionPlacement,
    val title: PromotionTitle,
    val imageUrl: ImageUrl?,
    val linkUrl: LinkUrl?,
    val period: DisplayPeriod,
    val displayOrder: DisplayOrder,
    val status: DisplayStatus,
    val visible: Boolean,
    val createdAt: Instant,
    val publishedAt: Instant?,
    val endedAt: Instant?,
) {
    companion object {
        fun of(
            model: PromotionModel,
            now: Instant,
        ): AdminPromotionResult =
            AdminPromotionResult(
                promotionId = model.promotionId,
                placement = model.placement,
                title = model.title,
                imageUrl = model.imageUrl,
                linkUrl = model.linkUrl,
                period = model.period,
                displayOrder = model.displayOrder,
                status = model.status,
                visible = model.isVisible(now),
                createdAt = model.createdAt,
                publishedAt = model.publishedAt,
                endedAt = model.endedAt,
            )
    }
}

data class AdminPromotionPageResult(
    val items: List<AdminPromotionResult>,
    val nextCursor: AdminDisplayCursor?,
) {
    companion object {
        fun of(
            rows: List<PromotionModel>,
            size: PageSize,
            now: Instant,
        ): AdminPromotionPageResult {
            val page = rows.take(size.value)
            val nextCursor =
                if (rows.size > size.value) {
                    page.last().let { AdminDisplayCursor(AdminDisplayCursor.Kind.PROMOTION, it.createdAt, it.promotionId.value) }
                } else {
                    null
                }
            return AdminPromotionPageResult(page.map { AdminPromotionResult.of(it, now) }, nextCursor)
        }
    }
}
