package com.gijun.commerce.client.web.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.model.OrderPage
import com.gijun.commerce.client.core.model.OrderQuery
import com.gijun.commerce.client.core.nav.OrderListParams
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.OrderRules
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.web.Backend
import com.gijun.commerce.client.web.Router
import com.gijun.commerce.client.web.platform.BrowserClock
import com.gijun.commerce.client.web.platform.formatDateTime
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.Icon
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.OrderStatusBadge
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.Price
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.Thumb
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.toast
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.jetbrains.compose.web.dom.Article
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul
import org.w3c.dom.HTMLElement

private const val ORDER_LINK_ID_PREFIX = "order-"
private const val THUMB_LIMIT = 3
private const val PENDING_POLL_MILLIS = 900L

private suspend fun awaitNextFrame() {
    suspendCancellableCoroutine { continuation ->
        window.requestAnimationFrame { window.requestAnimationFrame { continuation.resumeWith(Result.success(Unit)) } }
    }
}

@Composable
fun OrdersPage() {
    val params = OrderListParams.parse(Router.search)
    val query = OrderQuery(params.status)
    var page by remember(query) { mutableStateOf<Load<OrderPage>>(Load.Loading) }
    var loadingMore by remember(query) { mutableStateOf(false) }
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
    val filter = params.status
    LoadView(page, "주문 내역을 불러오는 중") { loaded ->
        if (loaded.items.isEmpty()) {
            Card {
                if (filter == null) {
                    StateBlock("receipt", "주문 내역이 없습니다", "상품을 골라 장바구니에 담고 주문해 보세요.") {
                        Button("상품 보러 가기", ButtonVariant.Primary, icon = "package") { Router.go(Route.PRODUCTS_URL) }
                    }
                } else {
                    StateBlock("receipt", "${OrderText.status(filter)} 상태의 주문이 없습니다", "다른 상태를 골라 보세요.")
                }
            }
            return@LoadView
        }
        val now = BrowserClock.nowMillis()
        Ul({ classes("order-list") }) {
            loaded.items.forEach { order -> Li { OrderCard(order, now) } }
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
                            if (firstNew != null) {
                                awaitNextFrame()
                                document.getElementById(ORDER_LINK_ID_PREFIX + firstNew).unsafeCast<HTMLElement?>()?.focus()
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

@Composable
private fun OrderCard(
    order: Order,
    now: Long,
) {
    val url = Route.orderUrl(order.orderId)
    val payable = OrderRules.canPay(order, now)
    val deadline = order.paymentDeadlineMillis
    val hidden = order.lines.size - THUMB_LIMIT
    Article({ classes("card", "order-card") }) {
        Div({ classes("order-card-head") }) {
            Span({ classes("order-card-date") }) { Text("${formatDateTime(order.placedAtMillis)} 주문") }
            OrderStatusBadge(order.status)
        }
        Div({ classes("order-card-body") }) {
            Div({ classes("order-card-thumbs") }) {
                order.lines.take(THUMB_LIMIT).forEach { line -> Thumb(line.imageUrl, "order-card-thumb") }
                if (hidden > 0) {
                    Span({ classes("order-card-more") }) {
                        Span({ attr("aria-hidden", "true") }) { Text("+$hidden") }
                    }
                }
            }
            Div({ classes("order-card-info") }) {
                AppLink(url, "order-card-name", id = ORDER_LINK_ID_PREFIX + order.orderId) { Text(OrderText.linesSummary(order)) }
                Span({ classes("order-card-note") }) {
                    Text(
                        if (payable && deadline != null) {
                            "${formatDateTime(deadline)}까지 결제해 주세요"
                        } else {
                            OrderText.note(order, now).headline
                        },
                    )
                }
            }
            Price(order.totalAmount, "order-card-amount")
        }
        Div({ classes("order-card-foot") }) {
            if (payable) {
                AppLink(url, "ds-button", "ds-button-sm") {
                    Icon("credit-card")
                    Span { Text("결제하기") }
                }
            }
            AppLink(url, "ds-button", "ds-button-secondary", "ds-button-sm") {
                Span { Text("주문 상세") }
                Icon("chevron-right")
            }
        }
    }
}
