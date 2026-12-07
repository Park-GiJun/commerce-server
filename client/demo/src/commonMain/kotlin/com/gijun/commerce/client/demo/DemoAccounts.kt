package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.UserRole

object DemoAccounts {
    const val ADMIN_EMAIL = "admin@example.com"

    fun roleOf(email: String): UserRole = if (email.trim().lowercase() == ADMIN_EMAIL) UserRole.ADMIN else UserRole.USER
}
