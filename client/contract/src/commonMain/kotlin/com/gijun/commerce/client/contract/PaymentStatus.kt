package com.gijun.commerce.client.contract

enum class PaymentStatus {
    APPROVED,
    DECLINED,
    ;

    companion object {
        fun of(wire: String?): PaymentStatus? = entries.firstOrNull { it.name == wire }
    }
}
