package com.gijun.commerce.contracts

import com.gijun.commerce.contracts.vo.ProductId

object EventIds {
    private const val PRODUCT_PUBLISHED = "product-published:"

    fun productPublished(productId: ProductId): String = PRODUCT_PUBLISHED + productId.value
}
