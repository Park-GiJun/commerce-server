package com.gijun.commerce.client.web.feature.support

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.Notice
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.SupportText
import com.gijun.commerce.client.web.platform.formatDate
import com.gijun.commerce.client.web.ui.AppLink
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

@Composable
fun NoticeList(notices: List<Notice>) {
    Ul({ classes("notice-list") }) {
        notices.forEach { notice ->
            Li {
                AppLink(Route.noticeUrl(notice.noticeId), "notice-row") {
                    Span({ classes("notice-category") }) { NoticeCategoryBadge(notice.category) }
                    Span({
                        classes("notice-title")
                        if (notice.pinned) classes("is-pinned")
                    }) {
                        if (notice.pinned) Span({ classes("ds-badge", "ds-badge-brand") }) { Text(SupportText.PINNED) }
                        Span { Text(notice.title) }
                    }
                    Span({ classes("notice-date") }) { Text(formatDate(notice.postedAtMillis)) }
                }
            }
        }
    }
}
