package com.gijun.commerce.display.application.dto.result

import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.vo.AdminDisplayCursor
import com.gijun.commerce.display.domain.display.vo.DisplayOrder
import com.gijun.commerce.display.domain.display.vo.DisplayPeriod
import com.gijun.commerce.display.domain.display.vo.PageSize
import com.gijun.commerce.display.domain.exhibition.model.ExhibitionModel
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionDescription
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionId
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionTitle
import com.gijun.commerce.display.domain.productcopy.model.ProductCopyModel
import java.time.Instant

data class DisplayProductResult(
    val productId: ProductId,
    val name: String,
    val price: Money,
    val imageUrl: ImageUrl?,
    val categoryId: CategoryId?,
) {
    companion object {
        fun from(copy: ProductCopyModel): DisplayProductResult =
            DisplayProductResult(copy.productId, copy.name, copy.price, copy.imageUrl, copy.categoryId)

        fun listOf(
            model: ExhibitionModel,
            copies: Map<ProductId, ProductCopyModel>,
            limit: Int = model.products.size,
        ): List<DisplayProductResult> =
            model.products.productIds
                .mapNotNull { copies[it] }
                .take(limit)
                .map(::from)
    }
}

data class ExhibitionResult(
    val exhibitionId: ExhibitionId,
    val title: ExhibitionTitle,
    val description: ExhibitionDescription,
    val period: DisplayPeriod,
    val products: List<DisplayProductResult>,
) {
    companion object {
        fun of(
            model: ExhibitionModel,
            products: List<DisplayProductResult>,
        ): ExhibitionResult = ExhibitionResult(model.exhibitionId, model.title, model.description, model.period, products)
    }
}

data class AdminExhibitionResult(
    val exhibitionId: ExhibitionId,
    val title: ExhibitionTitle,
    val description: ExhibitionDescription,
    val period: DisplayPeriod,
    val displayOrder: DisplayOrder,
    val status: DisplayStatus,
    val visible: Boolean,
    val createdAt: Instant,
    val productCount: Int,
    val products: List<DisplayProductResult>,
    val publishedAt: Instant?,
    val endedAt: Instant?,
) {
    companion object {
        fun of(
            model: ExhibitionModel,
            now: Instant,
            products: List<DisplayProductResult> = emptyList(),
        ): AdminExhibitionResult =
            AdminExhibitionResult(
                exhibitionId = model.exhibitionId,
                title = model.title,
                description = model.description,
                period = model.period,
                displayOrder = model.displayOrder,
                status = model.status,
                visible = model.isVisible(now),
                createdAt = model.createdAt,
                productCount = model.products.size,
                products = products,
                publishedAt = model.publishedAt,
                endedAt = model.endedAt,
            )
    }
}

data class AdminExhibitionPageResult(
    val items: List<AdminExhibitionResult>,
    val nextCursor: AdminDisplayCursor?,
) {
    companion object {
        fun of(
            rows: List<ExhibitionModel>,
            size: PageSize,
            now: Instant,
        ): AdminExhibitionPageResult {
            val page = rows.take(size.value)
            val nextCursor =
                if (rows.size > size.value) {
                    page.last().let { AdminDisplayCursor(AdminDisplayCursor.Kind.EXHIBITION, it.createdAt, it.exhibitionId.value) }
                } else {
                    null
                }
            return AdminExhibitionPageResult(page.map { AdminExhibitionResult.of(it, now) }, nextCursor)
        }
    }
}
