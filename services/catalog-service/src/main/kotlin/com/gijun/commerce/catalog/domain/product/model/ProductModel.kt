package com.gijun.commerce.catalog.domain.product.model

import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.domain.product.vo.ProductDescription
import com.gijun.commerce.catalog.domain.product.vo.ProductName
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import java.time.Instant

data class ProductModel(
    val productId: ProductId,
    val categoryId: CategoryId,
    val name: ProductName,
    val description: ProductDescription,
    val price: Money,
    val imageUrl: ImageUrl?,
    val status: ProductStatus,
    val createdAt: Instant,
    val publishedAt: Instant?,
) {
    init {
        require(price > Money.ZERO) { "상품 가격은 0보다 크다: $productId" }
        require((status == ProductStatus.PUBLISHED) == (publishedAt != null)) { "공개된 상품만 공개 시각이 있다: $productId" }
    }

    val isPublished: Boolean get() = status == ProductStatus.PUBLISHED
}
