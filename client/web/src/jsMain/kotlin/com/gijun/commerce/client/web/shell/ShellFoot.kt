package com.gijun.commerce.client.web.shell

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.PolicyText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.core.text.SupportText
import com.gijun.commerce.client.web.ui.AppLink
import org.jetbrains.compose.web.dom.Footer
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

@Composable
fun ShellFoot(route: Route) {
    Footer({ classes("shell-foot") }) {
        Nav({
            classes("shell-foot-links")
            attr("aria-label", SupportText.FOOT_LABEL)
        }) {
            AppLink(Route.SUPPORT_URL, current = route == Route.Support) { Text(SupportText.SUPPORT) }
            AppLink(Route.NOTICES_URL, current = route == Route.Notices || route is Route.Notice) { Text(SupportText.NOTICES) }
            AppLink(Route.FAQ_URL, current = route == Route.Faq) { Text(SupportText.FAQ) }
            AppLink(Route.TERMS_URL, current = route == Route.Terms) { Text(PolicyText.TERMS) }
            AppLink(Route.PRIVACY_URL, current = route == Route.Privacy) { Text(PolicyText.PRIVACY) }
        }
        P({ classes("shell-note") }) { Text(ShopText.FOOT_NOTE) }
    }
}
