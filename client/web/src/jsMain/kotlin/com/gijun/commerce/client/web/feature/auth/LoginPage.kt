package com.gijun.commerce.client.web.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.rule.EmailRules
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.AuthText
import com.gijun.commerce.client.demo.DemoAccounts
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.app.Session
import com.gijun.commerce.client.web.platform.awaitNextFrame
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.FormError
import com.gijun.commerce.client.web.ui.FormField
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.focusById
import com.gijun.commerce.client.web.ui.rememberSubmitState
import com.gijun.commerce.client.web.ui.toast
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

private const val EMAIL_ID = "login-email"

@Composable
fun LoginPage() {
    var email by remember { mutableStateOf("") }
    val form = rememberSubmitState()

    val shownError = AuthText.EMAIL_INVALID.takeIf { form.submitted && !EmailRules.isEmail(email) }
    LaunchedEffect(Unit) {
        awaitNextFrame()
        focusById(EMAIL_ID)
    }

    PageHeader(AuthText.TITLE, AuthText.LEAD)
    Card(null, "login-card") {
        Form(attrs = {
            classes("login-form")
            attr("novalidate", "")
            onSubmit { event ->
                event.preventDefault()
                form.submit(EMAIL_ID.takeIf { !EmailRules.isEmail(email) }) {
                    Session.signIn(email)
                    toast(AdminText.signedInAs(Session.isAdmin), Tone.Success)
                    Router.leaveLogin()
                }
            }
        }) {
            FormField(EMAIL_ID, AuthText.EMAIL, error = shownError) { describedBy ->
                Input(InputType.Email) {
                    id(EMAIL_ID)
                    classes("ds-input")
                    attr("autocomplete", "username")
                    attr("aria-required", "true")
                    value(email)
                    onInput { email = it.value }
                    if (shownError != null) attr("aria-invalid", "true")
                    if (describedBy != null) attr("aria-describedby", describedBy)
                }
            }
            FormError(form.failure)
            Button(AuthText.SUBMIT, ButtonVariant.Primary, block = true, submit = true, busy = form.busy)
            P({ classes("login-note") }) {
                Text(AdminText.loginNote(DemoAccounts.ADMIN_EMAIL))
            }
        }
    }
}
