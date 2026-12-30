package com.gijun.commerce.client.web.feature.member

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.OrderListParams
import com.gijun.commerce.client.core.text.AuthText
import com.gijun.commerce.client.core.text.MeText
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.core.text.ShellText
import com.gijun.commerce.client.core.text.UiText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.app.Session
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.ChipLink
import com.gijun.commerce.client.web.ui.Field
import com.gijun.commerce.client.web.ui.FilterChips
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.rememberLoad
import com.gijun.commerce.client.web.ui.rememberRetry
import org.jetbrains.compose.web.dom.Div

@Composable
fun MePage() {
    PageHeader(MeText.TITLE, MeText.LEAD)
    Div({ classes("me-layout") }) {
        MemberCard()
        Div({ classes("me-main") }) {
            Card(MeText.ORDERS_BY_STATUS) {
                FilterChips(
                    MeText.ORDERS_BY_STATUS,
                    listOf(ChipLink(UiText.ALL, OrderListParams().toUrl(), current = false)) +
                        OrderListParams.FILTERS.map { ChipLink(OrderText.status(it), OrderListParams(it).toUrl(), current = false) },
                )
            }
            RecentOrders()
        }
    }
}

@Composable
private fun MemberCard() {
    val retry = rememberRetry()
    val load = rememberLoad(Session.email, retry.turn) { Backend.api.me() }
    Card(MeText.INFO) {
        LoadView(load, MeText.INFO_LOADING, retry::again) { user ->
            Div({ classes("field-list") }) {
                Field(AuthText.EMAIL, user.email)
                Field(MeText.ROLE, MeText.role(user.role))
            }
        }
        Button(ShellText.LOGOUT, ButtonVariant.Secondary, icon = "log-out", block = true) { Router.signOut() }
    }
}
