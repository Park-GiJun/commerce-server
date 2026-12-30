package com.gijun.commerce.client.web.feature.auth

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.LoginReturn
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.AuthText
import com.gijun.commerce.client.core.text.PolicyText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.toast
import org.jetbrains.compose.web.dom.Text

@Composable
fun SignupPage() {
    val state = rememberCredentialState("signup")
    PageHeader(AuthText.SIGNUP, AuthText.SIGNUP_LEAD)
    CredentialForm(
        state = state,
        submitLabel = AuthText.SIGNUP,
        note = AuthText.SIGNUP_NOTE,
        passwordAutocomplete = "new-password",
        passwordHint = AuthText.PASSWORD_NEW_HINT,
        onSubmit = {
            Backend.api.signup(state.email, state.password)
            SignedUpEmail.hand(state.email.trim())
            toast(AuthText.SIGNED_UP, Tone.Success)
            Router.switchToLogin()
        },
    ) {
        CredentialLinks(PolicyText.SIGNUP_BEFORE) {
            AppLink(Route.TERMS_URL) { Text(PolicyText.TERMS) }
            AppLink(Route.PRIVACY_URL) { Text(PolicyText.PRIVACY) }
        }
        CredentialLinks(AuthText.LOGIN_ASK) {
            AppLink(LoginReturn.loginUrlKeeping(Router.search), replace = true) { Text(AuthText.LOGIN) }
        }
    }
}
