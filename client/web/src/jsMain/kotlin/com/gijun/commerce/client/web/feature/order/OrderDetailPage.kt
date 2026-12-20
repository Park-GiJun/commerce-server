package com.gijun.commerce.client.web.feature.order

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.OrderProgress
import com.gijun.commerce.client.core.rule.OrderRules
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.web.feature.common.OrderLineRow
import com.gijun.commerce.client.web.platform.formatDateTime
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.Field
import com.gijun.commerce.client.web.ui.Icon
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.toast
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

@Composable
fun OrderDetailPage(orderId: String) {
    val state = rememberOrderDetailState(orderId)

    AppLink(Route.ORDERS_URL, "back-link") {
        Icon("chevron-left")
        Span { Text("주문 내역") }
    }
    LoadView(state.view, "주문을 불러오는 중", onRetry = state::retry) { loaded ->
        val current = loaded.order
        PageHeader("주문 상세", "${formatDateTime(current.placedAtMillis)} 주문") {
            OrderStatusBadge(current, state.now)
            Button("새로 고침", ButtonVariant.Secondary, icon = "refresh-cw", small = true) {
                state.act { (state.refresh() as? Load.Failed)?.let { toast(it.message, Tone.Danger) } }
            }
        }
        Steps("주문 진행", OrderProgress.steps(current.status)) { step ->
            Span({ classes("step-label") }) { Text(OrderText.step(step.at)) }
        }
        Div({ classes("order-layout") }) {
            Div({ classes("order-notes") }) {
                StatusNoteCard(current, state.now, state.settlingWaitedMillis)
                if (OrderRules.isLateApproval(current.status, loaded.payments)) LateApprovalCard()
            }
            OrderSide(current, state)
            Div({ classes("order-main") }) {
                if (OrderRules.hasShipment(current.status)) ShipmentCard(loaded.shipments)
                if (current.shortages.isNotEmpty()) ShortagesCard(current)
                Card("주문 상품", "order-lines-card") {
                    Ul({ classes("order-lines") }) {
                        current.lines.forEach { line ->
                            Li({ classes("order-line") }) {
                                OrderLineRow(line.productId, line.productName, line.imageUrl, line.unitPrice, line.quantity, line.lineAmount)
                            }
                        }
                    }
                }
                Card("주문 정보") {
                    Div({ classes("field-list") }) {
                        Field("주문 번호", current.orderId, mono = true)
                        Field("받는 사람", current.shippingAddress.recipientName)
                        Field("연락처", current.shippingAddress.recipientPhone)
                        Field("주소", current.shippingAddress.address)
                    }
                }
                if (loaded.payments.isNotEmpty()) PaymentsCard(loaded.payments)
            }
        }
    }
}
