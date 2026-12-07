package com.gijun.commerce.client.contract

enum class OrderStatus {
    PENDING,
    REJECTED,
    AWAITING_PAYMENT,
    CANCELLED,
    PAID,
    SHIPPED,
    DELIVERED,
    ;

    companion object {
        fun of(wire: String?): OrderStatus? = entries.firstOrNull { it.name == wire }
    }
}
