package com.gijun.commerce.client.contract

enum class ShipmentStatus {
    READY,
    SHIPPED,
    DELIVERED,
    ;

    companion object {
        fun of(wire: String?): ShipmentStatus? = entries.firstOrNull { it.name == wire }
    }
}
