package com.gijun.commerce.client.web.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.rule.EmailRules
import com.gijun.commerce.client.core.rule.PasswordRules
import com.gijun.commerce.client.core.text.AuthText
import com.gijun.commerce.client.web.ui.SubmitState
import com.gijun.commerce.client.web.ui.rememberSubmitState

internal class CredentialState(
    idPrefix: String,
    initialEmail: String,
    val form: SubmitState,
) {
    val emailId = "$idPrefix-email"
    val passwordId = "$idPrefix-password"

    var email by mutableStateOf(initialEmail)
    var password by mutableStateOf("")

    val emailError: String? get() = AuthText.EMAIL_INVALID.takeIf { form.submitted && !EmailRules.isEmail(email) }

    val passwordError: String?
        get() = if (form.submitted) PasswordRules.problem(password)?.let { AuthText.passwordProblem(it) } else null

    val firstFieldId: String get() = if (email.isEmpty()) emailId else passwordId

    fun submit(action: suspend () -> Unit) {
        val firstInvalidId =
            when {
                !EmailRules.isEmail(email) -> emailId
                PasswordRules.problem(password) != null -> passwordId
                else -> null
            }
        form.submit(firstInvalidId, action)
    }
}

@Composable
internal fun rememberCredentialState(
    idPrefix: String,
    initialEmail: () -> String = { "" },
): CredentialState {
    val form = rememberSubmitState()
    return remember { CredentialState(idPrefix, initialEmail(), form) }
}
