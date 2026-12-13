package com.gijun.commerce.display.domain.exhibition.model

import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.exception.DisplayPeriodEndedException
import com.gijun.commerce.display.domain.display.service.DisplayVisibility
import com.gijun.commerce.display.domain.display.vo.DisplayOrder
import com.gijun.commerce.display.domain.display.vo.DisplayPeriod
import com.gijun.commerce.display.domain.exhibition.exception.InvalidExhibitionStateException
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionDescription
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionId
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionProducts
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionTitle
import java.time.Instant

data class ExhibitionModel(
    val exhibitionId: ExhibitionId,
    val title: ExhibitionTitle,
    val description: ExhibitionDescription,
    val period: DisplayPeriod,
    val displayOrder: DisplayOrder,
    val products: ExhibitionProducts,
    val status: DisplayStatus,
    val createdAt: Instant,
    val createdBy: UserId,
    val updatedAt: Instant,
    val updatedBy: UserId,
    val publishedAt: Instant?,
    val endedAt: Instant?,
) {
    init {
        require(!updatedAt.isBefore(createdAt)) { "고친 시각은 만든 시각보다 이르지 않다: $exhibitionId" }
        when (status) {
            DisplayStatus.DRAFT -> require(publishedAt == null && endedAt == null) { "초안은 공개 · 종료 시각이 없다: $exhibitionId" }
            DisplayStatus.PUBLISHED -> require(publishedAt != null && endedAt == null) { "공개된 기획전은 공개 시각만 있다: $exhibitionId" }
            DisplayStatus.ENDED -> require(endedAt != null) { "종료된 기획전은 종료 시각이 있다: $exhibitionId" }
        }
    }

    fun isVisible(now: Instant): Boolean = DisplayVisibility.isVisible(status, period, now)

    fun publish(
        publishedAt: Instant,
        publishedBy: UserId,
    ): ExhibitionModel {
        if (status != DisplayStatus.DRAFT) throw InvalidExhibitionStateException(exhibitionId.value, status.name)
        if (period.isOver(publishedAt)) throw DisplayPeriodEndedException(exhibitionId.value)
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
    ): ExhibitionModel =
        if (status == DisplayStatus.ENDED) {
            this
        } else {
            copy(status = DisplayStatus.ENDED, updatedAt = endedAt, updatedBy = endedBy, endedAt = endedAt)
        }

    companion object {
        fun create(
            exhibitionId: ExhibitionId,
            title: ExhibitionTitle,
            description: ExhibitionDescription,
            period: DisplayPeriod,
            displayOrder: DisplayOrder,
            products: ExhibitionProducts,
            createdAt: Instant,
            createdBy: UserId,
        ): ExhibitionModel =
            ExhibitionModel(
                exhibitionId = exhibitionId,
                title = title,
                description = description,
                period = period,
                displayOrder = displayOrder,
                products = products,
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
