package com.gijun.commerce.catalog.domain.product.enums

enum class ProductSort {
    LATEST,
    PRICE_ASC,
    PRICE_DESC,
    ;

    companion object {
        val DEFAULT = LATEST

        fun of(name: String): ProductSort = requireNotNull(entries.firstOrNull { it.name == name }) { "모르는 정렬이다: $name" }
    }
}
