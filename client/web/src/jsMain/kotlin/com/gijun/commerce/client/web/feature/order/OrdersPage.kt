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
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.core.text.ShopText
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
import com.gijun.commerce.client.web.ui.toast
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.browser.document
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul
import org.w3c.dom.HTMLElement

private const val PENDING_POLL_MILLIS = 900L

@Composable
fun OrdersPage() {
    val params = OrderListParams.parse(Router.search)
    val query = OrderQuery(params.status)
    var page by remember(query) { mutableStateOf<Load<OrderPage>>(Load.Loading) }
    var loadingMore by remember(query) { mutableStateOf(false) }
    val latest by rememberUpdatedState(query)
    val scope = rememberCoroutineScope()
    LaunchedEffect(query) { page = Load.of { Backend.api.orders(query) } }

    val settling =
        (page as? Load.Ready)
            ?.value
            ?.items
            ?.filter { OrderRules.isSettling(it.status) }
            ?.map { it.orderId }
            .orEmpty()
    LaunchedEffect(query, settling) {
        while (settling.isNotEmpty()) {
            delay(PENDING_POLL_MILLIS)
            val fresh = settling.mapNotNull { orderId -> (Load.of { Backend.api.order(orderId) } as? Load.Ready)?.value }
            val shown = (page as? Load.Ready)?.value ?: return@LaunchedEffect
            val merged = shown.items.map { order -> fresh.firstOrNull { it.orderId == order.orderId } ?: order }
            if (merged != shown.items) page = Load.Ready(shown.copy(items = merged))
        }
    }

    PageHeader("주문 내역", "주문 상태 · 결제 · 배송을 봅니다.")
    Nav({
        classes("filter-chips")
        attr("aria-label", "주문 상태로 좁히기")
    }) {
        AppLink(OrderListParams().toUrl(), "chip", current = params.status == null) { Text(OrderText.ALL) }
        OrderListParams.FILTERS.forEach { status ->
            AppLink(OrderListParams(status).toUrl(), "chip", current = params.status == status) { Text(OrderText.status(status)) }
        }
    }
    ListLoadView(query, page, "주문 내역을 불러오는 중") { shown, loaded ->
        val filter = shown.status
        if (loaded.items.isEmpty()) {
            Card {
                if (filter == null) {
                    StateBlock("receipt", ShopText.EMPTY_ORDERS_TITLE, ShopText.EMPTY_ORDERS_BODY) {
                        Button("상품 보러 가기", ButtonVariant.Primary, icon = "package") { Router.go(Route.PRODUCTS_URL) }
                    }
                } else {
                    StateBlock("receipt", "${OrderText.status(filter)} 상태의 주문이 없습니다", "다른 상태를 골라 보세요.")
                }
            }
            return@ListLoadView
        }
        val now = BrowserClock.nowMillis()
        Ul({ classes("order-list") }) {
            loaded.items.forEach { order -> key(order.orderId) { Li { OrderCard(order, now) } } }
        }
        val cursor = loaded.nextCursor
        if (cursor != null) {
            Div({ classes("more") }) {
                Button("더 보기", ButtonVariant.Secondary, icon = "chevron-down", extraClass = "ds-button-lg") {
                    if (loadingMore) return@Button
                    scope.launch {
                        loadingMore = true
                        try {
                            val next = Backend.api.orders(query.copy(cursor = cursor))
                            page = Load.Ready(OrderPage(loaded.items + next.items, next.nextCursor))
                            val firstNew = next.items.firstOrNull()?.orderId
                            if (firstNew != null && latest == query) {
                                awaitNextFrame()
                                document.getElementById(orderLinkId(firstNew)).unsafeCast<HTMLElement?>()?.focus()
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
            P({ classes("more-end") }) { Text("주문 ${loaded.items.size}건을 모두 봤습니다") }
        }
    }
}
