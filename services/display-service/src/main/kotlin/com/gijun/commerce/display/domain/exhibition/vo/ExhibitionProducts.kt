package com.gijun.commerce.display.domain.exhibition.vo

import com.gijun.commerce.contracts.vo.ProductId

data class ExhibitionProducts(
    val productIds: List<ProductId>,
) {
    init {
        require(productIds.size in MIN..MAX) { "기획전의 상품은 $MIN~${MAX}개다: ${productIds.size}" }
        require(productIds.toSet().size == productIds.size) { "기획전에 같은 상품을 두 번 넣을 수 없다" }
    }

    val size: Int get() = productIds.size

    companion object {
        const val MIN = 1
        const val MAX = 20
    }
}
