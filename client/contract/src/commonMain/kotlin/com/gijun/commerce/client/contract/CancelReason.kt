package com.gijun.commerce.client.contract

enum class CancelReason {
    USER_REQUESTED,
    PAYMENT_EXPIRED,
    ;

    companion object {
        fun of(wire: String?): CancelReason? = entries.firstOrNull { it.name == wire }
    }
}
