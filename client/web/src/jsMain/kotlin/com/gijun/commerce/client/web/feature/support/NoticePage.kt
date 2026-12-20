package com.gijun.commerce.client.web.feature.support

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.SupportText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.platform.formatDate
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.rememberLoad
import com.gijun.commerce.client.web.ui.rememberRetry
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun NoticePage(noticeId: String) {
    val retry = rememberRetry()
    val load = rememberLoad(noticeId, retry.turn) { Backend.support.notice(noticeId) }
    SupportCrumbs(SupportText.NOTICES, Route.NOTICES_URL)
    LoadView(load, SupportText.LOADING_NOTICE, retry::again) { notice ->
        if (notice == null) {
            PageHeader(SupportText.NOTICES)
            Card {
                StateBlock("bell", SupportText.NOTICE_GONE_TITLE, SupportText.NOTICE_GONE_BODY) {
                    Button(SupportText.NOTICES, ButtonVariant.Primary, icon = "list") { Router.go(Route.NOTICES_URL) }
                }
            }
            return@LoadView
        }
        PageHeader(notice.title)
        Div({ classes("notice-meta") }) {
            NoticeCategoryBadge(notice.category)
            if (notice.pinned) Span({ classes("ds-badge", "ds-badge-brand") }) { Text(SupportText.PINNED) }
            Span { Text(formatDate(notice.postedAtMillis)) }
        }
        Card(null, "notice-body") {
            notice.paragraphs.forEach { paragraph -> P { Text(paragraph) } }
        }
        Div({ classes("notice-foot") }) {
            Button(SupportText.NOTICES_BACK, ButtonVariant.Secondary, icon = "list") { Router.go(Route.NOTICES_URL) }
        }
    }
}
