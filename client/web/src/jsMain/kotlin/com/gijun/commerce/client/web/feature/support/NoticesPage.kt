package com.gijun.commerce.client.web.feature.support

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.text.SupportText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.rememberLoad
import com.gijun.commerce.client.web.ui.rememberRetry

@Composable
fun NoticesPage() {
    val retry = rememberRetry()
    val load = rememberLoad(retry.turn) { Backend.support.notices() }
    SupportCrumbs(SupportText.NOTICES)
    PageHeader(SupportText.NOTICES, SupportText.NOTICES_SUB)
    LoadView(load, SupportText.LOADING_NOTICES, retry::again) { notices ->
        Card(null, "notice-card") {
            if (notices.isEmpty()) {
                StateBlock("bell", SupportText.NOTICES_EMPTY_TITLE, SupportText.NOTICES_EMPTY_BODY)
            } else {
                NoticeList(notices)
            }
        }
    }
}
