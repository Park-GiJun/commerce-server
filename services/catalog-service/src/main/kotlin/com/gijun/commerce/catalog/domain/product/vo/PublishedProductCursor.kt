package com.gijun.commerce.catalog.domain.product.vo

import com.gijun.commerce.contracts.vo.ProductId
import java.time.Instant

data class PublishedProductCursor(
    val publishedAt: Instant,
    val productId: ProductId,
)
