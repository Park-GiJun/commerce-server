package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product.dto

import com.gijun.commerce.catalog.application.dto.query.ListInternalProductsQuery
import com.gijun.commerce.catalog.application.dto.result.InternalProductPageResult
import com.gijun.commerce.catalog.application.dto.result.InternalProductResult
import com.gijun.commerce.catalog.domain.product.service.PublishedProductCursorCodec
import com.gijun.commerce.catalog.domain.product.vo.PageSize
import com.gijun.commerce.catalog.shared.web.common.requestValue
import java.time.Instant

data class InternalProductListRequest(
    val size: String?,
    val cursor: String?,
) {
    fun toQuery(): ListInternalProductsQuery =
        ListInternalProductsQuery(
            size = requestValue("size") { size?.let { PageSize(it.toInt()) } ?: PageSize.DEFAULT },
            cursor = requestValue("cursor") { cursor?.let(PublishedProductCursorCodec::decode) },
        )
}

data class InternalProductResponse(
    val productId: String,
    val categoryId: String,
    val name: String,
    val price: Long,
    val imageUrl: String?,
    val publishedAt: Instant,
) {
    companion object {
        fun from(result: InternalProductResult): InternalProductResponse =
            InternalProductResponse(
                productId = result.productId.value,
                categoryId = result.categoryId.value,
                name = result.name.value,
                price = result.price.value,
                imageUrl = result.imageUrl?.value,
                publishedAt = result.publishedAt,
            )
    }
}

data class InternalProductPageResponse(
    val items: List<InternalProductResponse>,
    val nextCursor: String?,
) {
    companion object {
        fun from(result: InternalProductPageResult): InternalProductPageResponse =
            InternalProductPageResponse(
                items = result.items.map(InternalProductResponse::from),
                nextCursor = result.nextCursor?.let(PublishedProductCursorCodec::encode),
            )
    }
}
