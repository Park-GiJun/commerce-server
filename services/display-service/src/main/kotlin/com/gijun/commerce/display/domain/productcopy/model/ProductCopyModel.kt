package com.gijun.commerce.display.domain.productcopy.model

import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import java.time.Instant

data class ProductCopyModel(
    val productId: ProductId,
    val categoryId: CategoryId?,
    val name: String,
    val price: Money,
    val imageUrl: ImageUrl?,
    val publishedAt: Instant,
) {
    init {
        require(name.isNotBlank()) { "상품 이름은 비어 있을 수 없다: $productId" }
        require(price > Money.ZERO) { "상품 가격은 0보다 크다: $productId" }
    }
}
