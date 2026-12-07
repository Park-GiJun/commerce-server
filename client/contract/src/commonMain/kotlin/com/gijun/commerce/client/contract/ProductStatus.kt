package com.gijun.commerce.client.contract

enum class ProductStatus {
    DRAFT,
    PUBLISHED,
    ;

    companion object {
        fun of(wire: String?): ProductStatus? = entries.firstOrNull { it.name == wire }
    }
}
