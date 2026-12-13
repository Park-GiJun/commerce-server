package com.gijun.commerce.display.domain.promotion.model

import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.exception.DisplayPeriodEndedException
import com.gijun.commerce.display.domain.display.service.DisplayVisibility
import com.gijun.commerce.display.domain.display.vo.DisplayOrder
import com.gijun.commerce.display.domain.display.vo.DisplayPeriod
import com.gijun.commerce.display.domain.display.vo.LinkUrl
import com.gijun.commerce.display.domain.promotion.enums.PromotionPlacement
import com.gijun.commerce.display.domain.promotion.exception.InvalidPromotionStateException
import com.gijun.commerce.display.domain.promotion.vo.PromotionId
import com.gijun.commerce.display.domain.promotion.vo.PromotionTitle
import java.time.Instant

data class PromotionModel(
    val promotionId: PromotionId,
    val placement: PromotionPlacement,
    val title: PromotionTitle,
    val imageUrl: ImageUrl?,
    val linkUrl: LinkUrl?,
    val period: DisplayPeriod,
    val displayOrder: DisplayOrder,
    val status: DisplayStatus,
    val createdAt: Instant,
    val createdBy: UserId,
    val updatedAt: Instant,
    val updatedBy: UserId,
    val publishedAt: Instant?,
    val endedAt: Instant?,
) {
    init {
        require(placement != PromotionPlacement.BANNER || imageUrl != null) { "배너는 이미지 주소가 있어야 한다: $promotionId" }
        require(!updatedAt.isBefore(createdAt)) { "고친 시각은 만든 시각보다 이르지 않다: $promotionId" }
        when (status) {
            DisplayStatus.DRAFT -> require(publishedAt == null && endedAt == null) { "초안은 공개 · 종료 시각이 없다: $promotionId" }
            DisplayStatus.PUBLISHED -> require(publishedAt != null && endedAt == null) { "공개된 행사는 공개 시각만 있다: $promotionId" }
            DisplayStatus.ENDED -> require(endedAt != null) { "종료된 행사는 종료 시각이 있다: $promotionId" }
        }
    }

    fun isVisible(now: Instant): Boolean = DisplayVisibility.isVisible(status, period, now)

    fun publish(
        publishedAt: Instant,
        publishedBy: UserId,
    ): PromotionModel {
        if (status != DisplayStatus.DRAFT) throw InvalidPromotionStateException(promotionId.value, status.name)
        if (period.isOver(publishedAt)) throw DisplayPeriodEndedException(promotionId.value)
        return copy(
            status = DisplayStatus.PUBLISHED,
            updatedAt = publishedAt,
            updatedBy = publishedBy,
            publishedAt = publishedAt,
        )
    }

    fun end(
        endedAt: Instant,
        endedBy: UserId,
    ): PromotionModel =
        if (status == DisplayStatus.ENDED) {
            this
        } else {
            copy(status = DisplayStatus.ENDED, updatedAt = endedAt, updatedBy = endedBy, endedAt = endedAt)
        }

    companion object {
        fun create(
            promotionId: PromotionId,
            placement: PromotionPlacement,
            title: PromotionTitle,
            imageUrl: ImageUrl?,
            linkUrl: LinkUrl?,
            period: DisplayPeriod,
            displayOrder: DisplayOrder,
            createdAt: Instant,
            createdBy: UserId,
        ): PromotionModel =
            PromotionModel(
                promotionId = promotionId,
                placement = placement,
                title = title,
                imageUrl = imageUrl,
                linkUrl = linkUrl,
                period = period,
                displayOrder = displayOrder,
                status = DisplayStatus.DRAFT,
                createdAt = createdAt,
                createdBy = createdBy,
                updatedAt = createdAt,
                updatedBy = createdBy,
                publishedAt = null,
                endedAt = null,
            )
    }
}
