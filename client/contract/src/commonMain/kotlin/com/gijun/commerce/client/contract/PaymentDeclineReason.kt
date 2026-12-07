package com.gijun.commerce.client.contract

enum class PaymentDeclineReason {
    INSUFFICIENT_FUNDS,
    CARD_EXPIRED,
    ;

    companion object {
        fun of(wire: String?): PaymentDeclineReason? = entries.firstOrNull { it.name == wire }
    }
}
