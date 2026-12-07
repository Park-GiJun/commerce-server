package com.gijun.commerce.client.contract

enum class ReservationRejectReason {
    OUT_OF_STOCK,
    UNKNOWN_PRODUCT,
    ;

    companion object {
        fun of(wire: String?): ReservationRejectReason? = entries.firstOrNull { it.name == wire }
    }
}
