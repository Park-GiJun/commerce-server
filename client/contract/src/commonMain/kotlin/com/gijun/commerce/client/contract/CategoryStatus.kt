package com.gijun.commerce.client.contract

enum class CategoryStatus {
    ACTIVE,
    INACTIVE,
    ;

    companion object {
        fun of(wire: String?): CategoryStatus? = entries.firstOrNull { it.name == wire }
    }
}
