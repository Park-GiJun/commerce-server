package com.gijun.commerce.display.infrastructure.adapter.inbound.web.exhibition.dto

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.display.application.dto.command.CreateExhibitionCommand
import com.gijun.commerce.display.application.dto.query.ListAdminExhibitionsQuery
import com.gijun.commerce.display.application.dto.result.AdminExhibitionPageResult
import com.gijun.commerce.display.application.dto.result.AdminExhibitionResult
import com.gijun.commerce.display.application.dto.result.DisplayProductResult
import com.gijun.commerce.display.application.dto.result.ExhibitionResult
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.service.AdminDisplayCursorCodec
import com.gijun.commerce.display.domain.display.vo.AdminDisplayCursor
import com.gijun.commerce.display.domain.display.vo.DisplayOrder
import com.gijun.commerce.display.domain.display.vo.DisplayPeriod
import com.gijun.commerce.display.domain.display.vo.PageSize
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionDescription
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionProducts
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionTitle
import com.gijun.commerce.display.shared.web.common.requestValue
import java.time.Instant

data class CreateExhibitionRequest(
    val title: String? = null,
    val description: String? = null,
    val startsAt: Instant? = null,
    val endsAt: Instant? = null,
    val displayOrder: Int? = null,
    val productIds: List<String>? = null,
) {
    fun toCommand(actorId: UserId): CreateExhibitionCommand =
        CreateExhibitionCommand(
            title = requestValue("title") { ExhibitionTitle.of(requireNotNull(title) { "제목이 없다" }) },
            description = requestValue("description") { ExhibitionDescription.of(description.orEmpty()) },
            period =
                requestValue("startsAt") {
                    DisplayPeriod(requireNotNull(startsAt) { "시작 시각이 없다" }, requireNotNull(endsAt) { "끝 시각이 없다" })
                },
            displayOrder = requestValue("displayOrder") { displayOrder?.let(::DisplayOrder) ?: DisplayOrder.DEFAULT },
            products = requestValue("productIds") { ExhibitionProducts(productIds.orEmpty().map(::ProductId)) },
            actorId = actorId,
        )
}

data class AdminExhibitionListRequest(
    val status: String?,
    val size: String?,
    val cursor: String?,
) {
    fun toQuery(): ListAdminExhibitionsQuery =
        ListAdminExhibitionsQuery(
            status = requestValue("status") { status?.let(DisplayStatus::valueOf) },
            size = requestValue("size") { size?.let { PageSize(it.toInt()) } ?: PageSize.DEFAULT },
            cursor = requestValue("cursor") { cursor?.let { AdminDisplayCursorCodec.decode(it, AdminDisplayCursor.Kind.EXHIBITION) } },
        )
}

data class DisplayProductResponse(
    val productId: String,
    val name: String,
    val price: Long,
    val imageUrl: String?,
    val categoryId: String?,
) {
    companion object {
        fun from(result: DisplayProductResult): DisplayProductResponse =
            DisplayProductResponse(
                productId = result.productId.value,
                name = result.name,
                price = result.price.value,
                imageUrl = result.imageUrl?.value,
                categoryId = result.categoryId?.value,
            )
    }
}

data class ExhibitionResponse(
    val exhibitionId: String,
    val title: String,
    val description: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val products: List<DisplayProductResponse>,
) {
    companion object {
        fun from(result: ExhibitionResult): ExhibitionResponse =
            ExhibitionResponse(
                exhibitionId = result.exhibitionId.value,
                title = result.title.value,
                description = result.description.value,
                startsAt = result.period.startsAt,
                endsAt = result.period.endsAt,
                products = result.products.map(DisplayProductResponse::from),
            )
    }
}

data class ExhibitionListResponse(
    val items: List<ExhibitionResponse>,
) {
    companion object {
        fun from(results: List<ExhibitionResult>): ExhibitionListResponse = ExhibitionListResponse(results.map(ExhibitionResponse::from))
    }
}

data class AdminExhibitionResponse(
    val exhibitionId: String,
    val title: String,
    val description: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val displayOrder: Int,
    val status: String,
    val visible: Boolean,
    val createdAt: Instant,
    val productCount: Int,
    val products: List<DisplayProductResponse>,
    val publishedAt: Instant?,
    val endedAt: Instant?,
) {
    companion object {
        fun from(result: AdminExhibitionResult): AdminExhibitionResponse =
            AdminExhibitionResponse(
                exhibitionId = result.exhibitionId.value,
                title = result.title.value,
                description = result.description.value,
                startsAt = result.period.startsAt,
                endsAt = result.period.endsAt,
                displayOrder = result.displayOrder.value,
                status = result.status.name,
                visible = result.visible,
                createdAt = result.createdAt,
                productCount = result.productCount,
                products = result.products.map(DisplayProductResponse::from),
                publishedAt = result.publishedAt,
                endedAt = result.endedAt,
            )
    }
}

data class AdminExhibitionPageResponse(
    val items: List<AdminExhibitionResponse>,
    val nextCursor: String?,
) {
    companion object {
        fun from(result: AdminExhibitionPageResult): AdminExhibitionPageResponse =
            AdminExhibitionPageResponse(
                items = result.items.map(AdminExhibitionResponse::from),
                nextCursor = result.nextCursor?.let(AdminDisplayCursorCodec::encode),
            )
    }
}
