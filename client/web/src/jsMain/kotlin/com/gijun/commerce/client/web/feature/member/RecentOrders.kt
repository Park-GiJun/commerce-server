package com.gijun.commerce.client.web.feature.member

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.OrderPage
import com.gijun.commerce.client.core.model.OrderQuery
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.OrderPages
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.MeText
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.app.Session
import com.gijun.commerce.client.web.feature.common.AreaHead
import com.gijun.commerce.client.web.feature.common.OrderCard
import com.gijun.commerce.client.web.feature.common.rememberOrderWatch
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.rememberRetry
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Ul

private const val RECENT_SIZE = 3

@Composable
internal fun RecentOrders() {
    val email = Session.email
    val retry = rememberRetry()
    var page by remember(email, retry.turn) { mutableStateOf<Load<OrderPage>>(Load.Loading) }
    LaunchedEffect(email, retry.turn) { page = Load.of { Backend.api.orders(OrderQuery(size = RECENT_SIZE)) } }
    val watch =
        rememberOrderWatch(email, (page as? Load.Ready)?.value?.items.orEmpty()) { fresh ->
            val shown = (page as? Load.Ready)?.value ?: return@rememberOrderWatch
            page = Load.Ready(OrderPages.refreshed(shown, fresh))
        }

    Section({
        classes("display-area")
        attr("aria-label", MeText.RECENT_ORDERS)
    }) {
        val more = Route.ORDERS_URL.takeIf { (page as? Load.Ready)?.value?.items?.isNotEmpty() == true }
        AreaHead(MeText.RECENT_ORDERS, moreUrl = more)
        LoadView(page, OrderText.LIST_LOADING, retry::again) { loaded ->
            if (loaded.items.isEmpty()) {
                Card {
                    StateBlock("receipt", ShopText.EMPTY_ORDERS_TITLE, ShopText.EMPTY_ORDERS_BODY) {
                        Button(SalesText.BROWSE_PRODUCTS, ButtonVariant.Primary, icon = "package") { Router.go(Route.PRODUCTS_URL) }
                    }
                }
            } else {
                Ul({ classes("order-list") }) {
                    loaded.items.forEach { order ->
                        key(order.orderId) { Li { OrderCard(order, watch.now, watch.settlingWaitedMillis) } }
                    }
                }
            }
        }
    }
}
