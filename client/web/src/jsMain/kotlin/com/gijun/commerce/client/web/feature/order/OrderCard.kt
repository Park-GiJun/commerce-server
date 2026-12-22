package com.gijun.commerce.client.web.feature.order

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.OrderRules
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.core.text.PaymentText
import com.gijun.commerce.client.web.feature.common.Price
import com.gijun.commerce.client.web.feature.common.Thumb
import com.gijun.commerce.client.web.platform.formatDateTime
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Icon
import org.jetbrains.compose.web.dom.Article
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private const val ORDER_LINK_ID_PREFIX = "order-"
private const val THUMB_LIMIT = 3

fun orderLinkId(orderId: String): String = ORDER_LINK_ID_PREFIX + orderId

@Composable
fun OrderCard(
    order: Order,
    now: Long,
    settlingWaitedMillis: Long,
) {
    val url = Route.orderUrl(order.orderId)
    val payable = OrderRules.canPay(order, now)
    val deadline = order.paymentDeadlineMillis
    val hidden = order.lines.size - THUMB_LIMIT
    Article({ classes("card", "order-card") }) {
        Div({ classes("order-card-head") }) {
            Span({ classes("order-card-date") }) { Text(OrderText.placedAt(formatDateTime(order.placedAtMillis))) }
            OrderStatusBadge(order, now)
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
                AppLink(url, "order-card-name", id = orderLinkId(order.orderId)) { Text(OrderText.linesSummary(order)) }
                Span({ classes("order-card-note") }) {
                    Text(
                        if (payable && deadline != null) {
                            PaymentText.payWithin(now, deadline)
                        } else {
                            OrderText.note(order, now, settlingWaitedMillis).headline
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
                    Span { Text(PaymentText.PAY) }
                }
            }
            AppLink(url, "ds-button", "ds-button-secondary", "ds-button-sm") {
                Span { Text(OrderText.DETAIL_TITLE) }
                Icon("chevron-right")
            }
        }
    }
}
