package com.gijun.commerce.display.infrastructure.adapter.inbound.web.promotion.dto

import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.display.application.dto.command.CreatePromotionCommand
import com.gijun.commerce.display.application.dto.query.ListAdminPromotionsQuery
import com.gijun.commerce.display.application.dto.result.AdminPromotionPageResult
import com.gijun.commerce.display.application.dto.result.AdminPromotionResult
import com.gijun.commerce.display.application.dto.result.PromotionResult
import com.gijun.commerce.display.application.dto.result.VisiblePromotionsResult
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.service.AdminDisplayCursorCodec
import com.gijun.commerce.display.domain.display.vo.AdminDisplayCursor
import com.gijun.commerce.display.domain.display.vo.DisplayOrder
import com.gijun.commerce.display.domain.display.vo.DisplayPeriod
import com.gijun.commerce.display.domain.display.vo.LinkUrl
import com.gijun.commerce.display.domain.display.vo.PageSize
import com.gijun.commerce.display.domain.promotion.enums.PromotionPlacement
import com.gijun.commerce.display.domain.promotion.vo.PromotionTitle
import com.gijun.commerce.display.shared.web.common.requestValue
import java.time.Instant

data class CreatePromotionRequest(
    val placement: String? = null,
    val title: String? = null,
    val imageUrl: String? = null,
    val linkUrl: String? = null,
    val startsAt: Instant? = null,
    val endsAt: Instant? = null,
    val displayOrder: Int? = null,
) {
    fun toCommand(actorId: UserId): CreatePromotionCommand {
        val placement = requestValue("placement") { PromotionPlacement.valueOf(requireNotNull(placement) { "자리가 없다" }) }
        val image = requestValue("imageUrl") { imageUrl?.let(::ImageUrl) }
        requestValue("imageUrl") { require(placement != PromotionPlacement.BANNER || image != null) { "배너는 이미지 주소가 있어야 한다" } }
        return CreatePromotionCommand(
            placement = placement,
            title = requestValue("title") { PromotionTitle.of(requireNotNull(title) { "제목이 없다" }) },
            imageUrl = image,
            linkUrl = requestValue("linkUrl") { linkUrl?.let(::LinkUrl) },
            period =
                requestValue("startsAt") {
                    DisplayPeriod(requireNotNull(startsAt) { "시작 시각이 없다" }, requireNotNull(endsAt) { "끝 시각이 없다" })
                },
            displayOrder = requestValue("displayOrder") { displayOrder?.let(::DisplayOrder) ?: DisplayOrder.DEFAULT },
            actorId = actorId,
        )
    }
}

data class AdminPromotionListRequest(
    val status: String?,
    val size: String?,
    val cursor: String?,
) {
    fun toQuery(): ListAdminPromotionsQuery =
        ListAdminPromotionsQuery(
            status = requestValue("status") { status?.let(DisplayStatus::valueOf) },
            size = requestValue("size") { size?.let { PageSize(it.toInt()) } ?: PageSize.DEFAULT },
            cursor = requestValue("cursor") { cursor?.let { AdminDisplayCursorCodec.decode(it, AdminDisplayCursor.Kind.PROMOTION) } },
        )
}

data class PromotionResponse(
    val promotionId: String,
    val title: String,
    val imageUrl: String?,
    val linkUrl: String?,
    val startsAt: Instant,
    val endsAt: Instant,
) {
    companion object {
        fun from(result: PromotionResult): PromotionResponse =
            PromotionResponse(
                promotionId = result.promotionId.value,
                title = result.title.value,
                imageUrl = result.imageUrl?.value,
                linkUrl = result.linkUrl?.value,
                startsAt = result.period.startsAt,
                endsAt = result.period.endsAt,
            )
    }
}

data class VisiblePromotionsResponse(
    val strip: PromotionResponse?,
    val banners: List<PromotionResponse>,
) {
    companion object {
        fun from(result: VisiblePromotionsResult): VisiblePromotionsResponse =
            VisiblePromotionsResponse(result.strip?.let(PromotionResponse::from), result.banners.map(PromotionResponse::from))
    }
}

data class AdminPromotionResponse(
    val promotionId: String,
    val placement: String,
    val title: String,
    val imageUrl: String?,
    val linkUrl: String?,
    val startsAt: Instant,
    val endsAt: Instant,
    val displayOrder: Int,
    val status: String,
    val visible: Boolean,
    val createdAt: Instant,
    val publishedAt: Instant?,
    val endedAt: Instant?,
) {
    companion object {
        fun from(result: AdminPromotionResult): AdminPromotionResponse =
            AdminPromotionResponse(
                promotionId = result.promotionId.value,
                placement = result.placement.name,
                title = result.title.value,
                imageUrl = result.imageUrl?.value,
                linkUrl = result.linkUrl?.value,
                startsAt = result.period.startsAt,
                endsAt = result.period.endsAt,
                displayOrder = result.displayOrder.value,
                status = result.status.name,
                visible = result.visible,
                createdAt = result.createdAt,
                publishedAt = result.publishedAt,
                endedAt = result.endedAt,
            )
    }
}

data class AdminPromotionPageResponse(
    val items: List<AdminPromotionResponse>,
    val nextCursor: String?,
) {
    companion object {
        fun from(result: AdminPromotionPageResult): AdminPromotionPageResponse =
            AdminPromotionPageResponse(
                items = result.items.map(AdminPromotionResponse::from),
                nextCursor = result.nextCursor?.let(AdminDisplayCursorCodec::encode),
            )
    }
}
