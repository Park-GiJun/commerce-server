package com.gijun.commerce.client.core.rule

import com.gijun.commerce.client.contract.CommerceRules

enum class PasswordProblem {
    TOO_SHORT,
    TOO_LONG,
}

object PasswordRules {
    fun problem(password: String): PasswordProblem? =
        when {
            CommerceRules.isPassword(password) -> null
            password.length < CommerceRules.PASSWORD_MIN_LENGTH -> PasswordProblem.TOO_SHORT
            else -> PasswordProblem.TOO_LONG
        }
}
