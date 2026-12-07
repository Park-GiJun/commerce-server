package com.gijun.commerce.client.contract

enum class ProductSort {
    LATEST,
    PRICE_ASC,
    PRICE_DESC,
    ;

    companion object {
        val DEFAULT = LATEST

        fun of(wire: String?): ProductSort? = entries.firstOrNull { it.name == wire }
    }
}
