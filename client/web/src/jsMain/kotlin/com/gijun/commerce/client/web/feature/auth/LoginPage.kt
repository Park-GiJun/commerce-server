package com.gijun.commerce.client.web.feature.auth

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.LoginReturn
import com.gijun.commerce.client.core.text.AuthText
import com.gijun.commerce.client.demo.DemoAccounts
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.app.Session
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.toast
import org.jetbrains.compose.web.dom.Text

@Composable
fun LoginPage() {
    val state = rememberCredentialState("login") { SignedUpEmail.take().orEmpty() }
    PageHeader(AuthText.LOGIN, AuthText.LEAD)
    CredentialForm(
        state = state,
        submitLabel = AuthText.LOGIN,
        note = AuthText.loginNote(DemoAccounts.ADMIN_EMAIL),
        passwordAutocomplete = "current-password",
        passwordHint = AuthText.PASSWORD_WARNING,
        onSubmit = {
            Session.signIn(state.email, state.password)
            toast(AuthText.signedInAs(Session.isAdmin), Tone.Success)
            Router.leaveLogin()
        },
    ) {
        CredentialLinks(AuthText.SIGNUP_ASK) {
            AppLink(LoginReturn.signupUrlKeeping(Router.search), replace = true) { Text(AuthText.SIGNUP) }
        }
    }
}
