package com.gijun.commerce.catalog.domain.product.vo

@JvmInline
value class PageSize(
    val value: Int,
) {
    init {
        require(value in MIN..MAX) { "페이지 크기는 $MIN~$MAX 이다: $value" }
    }

    companion object {
        const val MIN = 1
        const val MAX = 50
        val DEFAULT = PageSize(20)
    }
}
