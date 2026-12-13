package com.gijun.commerce.catalog.application.dto.result

import com.gijun.commerce.catalog.domain.product.model.ProductModel
import com.gijun.commerce.catalog.domain.product.service.PublishedProductCursorCodec
import com.gijun.commerce.catalog.domain.product.vo.PageSize
import com.gijun.commerce.catalog.domain.product.vo.ProductName
import com.gijun.commerce.catalog.domain.product.vo.PublishedProductCursor
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import java.time.Instant

data class InternalProductResult(
    val productId: ProductId,
    val categoryId: CategoryId,
    val name: ProductName,
    val price: Money,
    val imageUrl: ImageUrl?,
    val publishedAt: Instant,
) {
    companion object {
        fun from(model: ProductModel): InternalProductResult =
            InternalProductResult(
                productId = model.productId,
                categoryId = model.categoryId,
                name = model.name,
                price = model.price,
                imageUrl = model.imageUrl,
                publishedAt = checkNotNull(model.publishedAt) { "공개되지 않은 상품은 조회 결과로 내보내지 않는다: ${model.productId}" },
            )
    }
}

data class InternalProductPageResult(
    val items: List<InternalProductResult>,
    val nextCursor: PublishedProductCursor?,
) {
    companion object {
        fun of(
            rows: List<ProductModel>,
            size: PageSize,
        ): InternalProductPageResult {
            val page = rows.take(size.value)
            val nextCursor = if (rows.size > size.value) PublishedProductCursorCodec.after(page.last()) else null
            return InternalProductPageResult(page.map(InternalProductResult::from), nextCursor)
        }
    }
}
