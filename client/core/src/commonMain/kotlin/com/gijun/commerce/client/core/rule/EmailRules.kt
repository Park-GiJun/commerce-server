package com.gijun.commerce.client.core.rule

object EmailRules {
    private val EMAIL = Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")

    fun isEmail(text: String): Boolean = EMAIL.matches(text.trim())
}
