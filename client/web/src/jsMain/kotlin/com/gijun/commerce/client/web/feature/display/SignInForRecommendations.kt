package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.ShellText
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Text

@Composable
fun SignInForRecommendations() {
    Section({
        classes("display-area", "recommend-signin")
        attr("aria-label", DisplayText.RECOMMENDATIONS)
    }) {
        Div({ classes("recommend-signin-text") }) {
            H2({ classes("display-area-title") }) { Text(DisplayText.RECOMMENDATIONS) }
            P({ classes("display-area-sub") }) { Text(DisplayText.RECOMMENDATIONS_SIGN_IN) }
        }
        Button(ShellText.LOGIN, ButtonVariant.Primary, icon = "log-in") { Router.goLogin() }
    }
}
