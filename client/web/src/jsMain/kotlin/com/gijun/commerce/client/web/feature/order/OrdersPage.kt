package com.gijun.commerce.client.web.feature.order

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.OrderPage
import com.gijun.commerce.client.core.model.OrderQuery
import com.gijun.commerce.client.core.nav.OrderListParams
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.OrderRules
import com.gijun.commerce.client.core.rule.SettlingWait
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.core.text.UiText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.platform.BrowserClock
import com.gijun.commerce.client.web.platform.awaitNextFrame
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.ListLoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.focusById
import com.gijun.commerce.client.web.ui.rememberRetry
import com.gijun.commerce.client.web.ui.toast
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

private const val TICK_MILLIS = 1_000L
private const val EXPIRY_POLL_TICKS = 5

@Composable
fun OrdersPage() {
    val params = OrderListParams.parse(Router.search)
    val query = OrderQuery(params.status)
    val retry = rememberRetry()
    var page by remember(query, retry.turn) { mutableStateOf<Load<OrderPage>>(Load.Loading) }
    var loadingMore by remember(query) { mutableStateOf(false) }
    var now by remember { mutableStateOf(BrowserClock.nowMillis()) }
    var settlingWaited by remember(query) { mutableStateOf(0L) }
    val latest by rememberUpdatedState(query)
    val scope = rememberCoroutineScope()
    LaunchedEffect(query, retry.turn) { page =Load.of { Backend.api.orders(query) } }

    suspend fun reload(orderIds: List<String>) {
        val fresh = orderIds.mapNotNull { orderId -> (Load.of { Backend.api.order(orderId) } as? Load.Ready)?.value }
        val shown = (page as? Load.Ready)?.value ?: return
        val merged = shown.items.map { order -> fresh.firstOrNull { it.orderId == order.orderId } ?: order }
        if (merged != shown.items) page = Load.Ready(shown.copy(items = merged))
    }

    val items = (page as? Load.Ready)?.value?.items.orEmpty()
    val settling = items.filter { OrderRules.isSettling(it.status) }.map { it.orderId }
    val timed = items.any { OrderRules.canCancel(it.status) }
    LaunchedEffect(query, settling) {
        val since = BrowserClock.nowMillis()
        settlingWaited = 0L
        while (settling.isNotEmpty()) {
            delay(SettlingWait.pollMillis(settlingWaited))
            reload(settling)
            now = BrowserClock.nowMillis()
            settlingWaited = now - since
        }
    }
    LaunchedEffect(query, timed) {
        var ticks = 0
        while (timed) {
            delay(TICK_MILLIS)
            now = BrowserClock.nowMillis()
            ticks++
            if (ticks % EXPIRY_POLL_TICKS != 0) continue
            val due = (page as? Load.Ready)?.value?.items.orEmpty().filter { OrderRules.isExpiryDue(it, now) }
            if (due.isNotEmpty()) reload(due.map { it.orderId })
        }
    }

    PageHeader(OrderText.LIST_TITLE, OrderText.LIST_LEAD)
    Nav({
        classes("filter-chips")
        attr("aria-label", OrderText.FILTER_LABEL)
    }) {
        AppLink(OrderListParams().toUrl(), "chip", current = params.status == null) { Text(UiText.ALL) }
        OrderListParams.FILTERS.forEach { status ->
            AppLink(OrderListParams(status).toUrl(), "chip", current = params.status == status) { Text(OrderText.status(status)) }
        }
    }
    ListLoadView(query, page, OrderText.LIST_LOADING, onRetry = retry::again) { shown, loaded ->
        val filter = shown.status
        if (loaded.items.isEmpty()) {
            Card {
                if (filter == null) {
                    StateBlock("receipt", ShopText.EMPTY_ORDERS_TITLE, ShopText.EMPTY_ORDERS_BODY) {
                        Button(SalesText.BROWSE_PRODUCTS, ButtonVariant.Primary, icon = "package") { Router.go(Route.PRODUCTS_URL) }
                    }
                } else {
                    StateBlock("receipt", OrderText.emptyFiltered(filter), OrderText.EMPTY_FILTERED_BODY)
                }
            }
            return@ListLoadView
        }
        Ul({ classes("order-list") }) {
            loaded.items.forEach { order -> key(order.orderId) { Li { OrderCard(order, now, settlingWaited) } } }
        }
        val cursor = loaded.nextCursor
        if (cursor != null) {
            Div({ classes("more") }) {
                Button(UiText.MORE, ButtonVariant.Secondary, icon = "chevron-down", extraClass = "ds-button-lg", busy = loadingMore) {
                    if (loadingMore) return@Button
                    scope.launch {
                        loadingMore = true
                        try {
                            val next = Backend.api.orders(query.copy(cursor = cursor))
                            page = Load.Ready(OrderPage(loaded.items + next.items, next.nextCursor))
                            val firstNew = next.items.firstOrNull()?.orderId
                            if (firstNew != null && latest == query) {
                                awaitNextFrame()
                                focusById(orderLinkId(firstNew))
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            toast(ErrorText.of(e), Tone.Danger)
                        } finally {
                            loadingMore = false
                        }
                    }
                }
            }
        } else {
            P({ classes("more-end") }) { Text(OrderText.allSeen(loaded.items.size)) }
        }
    }
}
