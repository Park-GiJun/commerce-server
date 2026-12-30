package com.gijun.commerce.client.web.feature.auth

internal object SignedUpEmail {
    private var email: String? = null

    fun hand(value: String) {
        email = value
    }

    fun take(): String? = email.also { email = null }
}
