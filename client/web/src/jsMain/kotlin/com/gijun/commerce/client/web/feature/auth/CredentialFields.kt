package com.gijun.commerce.client.web.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.text.AuthText
import com.gijun.commerce.client.web.ui.FormField
import com.gijun.commerce.client.web.ui.IconButton
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Input

@Composable
internal fun CredentialFields(
    state: CredentialState,
    passwordAutocomplete: String,
    passwordHint: String,
) {
    FormField(state.emailId, AuthText.EMAIL, error = state.emailError) { describedBy ->
        Input(InputType.Email) {
            id(state.emailId)
            classes("ds-input")
            attr("autocomplete", "username")
            attr("aria-required", "true")
            value(state.email)
            onInput { state.email = it.value }
            if (state.emailError != null) attr("aria-invalid", "true")
            if (describedBy != null) attr("aria-describedby", describedBy)
        }
    }
    var shown by remember { mutableStateOf(false) }
    FormField(state.passwordId, AuthText.PASSWORD, error = state.passwordError, hint = passwordHint) { describedBy ->
        Div({ classes("password-control") }) {
            Input(if (shown) InputType.Text else InputType.Password) {
                id(state.passwordId)
                classes("ds-input")
                attr("autocomplete", passwordAutocomplete)
                attr("autocapitalize", "none")
                attr("spellcheck", "false")
                attr("aria-required", "true")
                value(state.password)
                onInput { state.password = it.value }
                if (state.passwordError != null) attr("aria-invalid", "true")
                if (describedBy != null) attr("aria-describedby", describedBy)
            }
            IconButton(
                icon = if (shown) "eye-off" else "eye",
                label = if (shown) AuthText.PASSWORD_HIDE else AuthText.PASSWORD_SHOW,
                controls = state.passwordId,
            ) { shown = !shown }
        }
    }
}
