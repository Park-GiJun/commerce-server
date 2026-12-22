package com.gijun.commerce.client.web.feature.support

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.SupportRules
import com.gijun.commerce.client.core.text.SupportText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.Icon
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.rememberLoad
import com.gijun.commerce.client.web.ui.rememberRetry
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun SupportPage() {
    val retry = rememberRetry()
    val load = rememberLoad(retry.turn) { SupportRules.top(Backend.support.faqs()) to SupportRules.latest(Backend.support.notices()) }
    SupportCrumbs()
    PageHeader(SupportText.SUPPORT, SupportText.SUPPORT_SUB)
    SupportShortcuts()
    LoadView(load, SupportText.LOADING_SUPPORT, retry::again) { (faqs, notices) ->
        Div({ classes("support-grid") }) {
            Card(SupportText.FAQ_TOP) {
                FaqList(faqs, nested = true)
                More(Route.FAQ_URL, SupportText.FAQ_MORE)
            }
            Div({ classes("support-side") }) {
                Card(SupportText.NOTICES) {
                    NoticeList(notices)
                    More(Route.NOTICES_URL, SupportText.NOTICES_MORE)
                }
                SupportContact()
            }
        }
    }
}

@Composable
private fun More(
    url: String,
    label: String,
) {
    AppLink(url, "card-more") {
        Span { Text(label) }
        Icon("arrow-right")
    }
}
