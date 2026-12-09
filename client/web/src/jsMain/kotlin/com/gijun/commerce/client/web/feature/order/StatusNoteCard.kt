package com.gijun.commerce.client.web.feature.order

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.OrderRules
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Icon
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Text

@Composable
fun StatusNoteCard(
    order: Order,
    now: Long,
) {
    val note = OrderText.note(order, now)
    val overdue = OrderRules.isOverdue(order, now)
    val tone =
        when (order.status) {
            OrderStatus.PENDING -> "is-info"
            OrderStatus.AWAITING_PAYMENT -> if (overdue) "is-danger" else "is-warning"
            OrderStatus.REJECTED -> "is-danger"
            OrderStatus.CANCELLED -> "is-neutral"
            OrderStatus.PAID, OrderStatus.SHIPPED, OrderStatus.DELIVERED -> "is-success"
        }
    val icon =
        when (order.status) {
            OrderStatus.PENDING -> "loader-circle"
            OrderStatus.AWAITING_PAYMENT -> if (overdue) "clock" else "credit-card"
            OrderStatus.REJECTED -> "circle-x"
            OrderStatus.CANCELLED -> "ban"
            OrderStatus.PAID -> "circle-check"
            OrderStatus.SHIPPED -> "truck"
            OrderStatus.DELIVERED -> "package-check"
        }
    Section({
        classes("card", "order-note", tone)
        attr("role", "status")
        attr("aria-live", "polite")
    }) {
        if (order.status == OrderStatus.PENDING) Icon(icon, "ds-icon-xl", "order-note-icon", "spinner-icon") else Icon(icon, "ds-icon-xl", "order-note-icon")
        Div({ classes("order-note-text") }) {
            H2({ classes("order-note-title") }) { Text(note.headline) }
            P({ classes("order-note-detail") }) { Text(note.detail) }
        }
        when (order.status) {
            OrderStatus.REJECTED -> Button("장바구니 보기", ButtonVariant.Primary, icon = "shopping-cart") { Router.go(Route.CART_URL) }
            OrderStatus.CANCELLED -> Button("상품 보러 가기", ButtonVariant.Secondary, icon = "package") { Router.go(Route.PRODUCTS_URL) }
            else -> Unit
        }
    }
}
