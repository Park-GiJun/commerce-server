package com.gijun.commerce.client.contract

enum class UserRole {
    USER,
    ADMIN,
    ;

    companion object {
        fun of(wire: String?): UserRole? = entries.firstOrNull { it.name == wire }
    }
}
