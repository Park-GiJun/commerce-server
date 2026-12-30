package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.UserRole
import com.gijun.commerce.client.core.rule.EmailRules

object DemoAccounts {
    const val ADMIN_EMAIL = "admin@example.com"

    fun roleOf(email: String): UserRole = if (EmailRules.normalize(email) == ADMIN_EMAIL) UserRole.ADMIN else UserRole.USER
}

internal fun DemoState.signUp(
    email: String,
    password: String,
): Change<String> {
    val userId = credentialEmail(email, password)
    if (userId == DemoAccounts.ADMIN_EMAIL || userId in signedUpEmails) fail(ApiErrorCode.EMAIL_DUPLICATED)
    return Change(copy(signedUpEmails = signedUpEmails + userId), userId)
}

internal fun credentialEmail(
    email: String,
    password: String,
): String {
    val normalized = EmailRules.normalize(email)
    if (!CommerceRules.isEmail(normalized) || !CommerceRules.isPassword(password)) fail(ApiErrorCode.INVALID_REQUEST)
    return normalized
}
