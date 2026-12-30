package com.gijun.commerce.client.web.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.gijun.commerce.client.web.platform.awaitNextFrame
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.FormError
import com.gijun.commerce.client.web.ui.focusById
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

@Composable
internal fun CredentialForm(
    state: CredentialState,
    submitLabel: String,
    note: String,
    passwordAutocomplete: String,
    passwordHint: String,
    onSubmit: suspend () -> Unit,
    foot: @Composable () -> Unit,
) {
    LaunchedEffect(Unit) {
        awaitNextFrame()
        focusById(state.firstFieldId)
    }
    Card(null, "login-card") {
        Form(attrs = {
            classes("login-form")
            attr("novalidate", "")
            onSubmit { event ->
                event.preventDefault()
                state.submit(onSubmit)
            }
        }) {
            CredentialFields(state, passwordAutocomplete, passwordHint)
            FormError(state.form.failure)
            Button(submitLabel, ButtonVariant.Primary, block = true, submit = true, busy = state.form.busy)
            P({ classes("login-note") }) { Text(note) }
        }
        foot()
    }
}

@Composable
internal fun CredentialLinks(
    label: String,
    links: @Composable () -> Unit,
) {
    P({ classes("login-switch") }) {
        Text(label)
        links()
    }
}
