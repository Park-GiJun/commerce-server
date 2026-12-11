package com.gijun.commerce.contracts.message

import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import java.time.Instant

data class ProductPublishedV1(
    val productId: ProductId,
    val name: String,
    val price: Money,
    val imageUrl: ImageUrl? = null,
    val categoryId: CategoryId? = null,
    val publishedAt: Instant,
) {
    init {
        require(name.isNotBlank()) { "name 은 비어 있을 수 없다" }
        require(price > Money.ZERO) { "price 는 0 보다 커야 한다: $price" }
    }
}
