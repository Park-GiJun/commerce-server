package com.gijun.commerce.client.web.feature.order

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.core.text.OrderText
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private val OrderStatus.badge: String
    get() =
        when (this) {
            OrderStatus.PENDING -> "ds-badge-info"
            OrderStatus.AWAITING_PAYMENT -> "ds-badge-warning"
            OrderStatus.PAID, OrderStatus.SHIPPED -> "ds-badge-brand"
            OrderStatus.DELIVERED -> "ds-badge-success"
            OrderStatus.REJECTED, OrderStatus.CANCELLED -> "ds-badge-danger"
        }

@Composable
fun OrderStatusBadge(status: OrderStatus) {
    Span({ classes("ds-badge", status.badge) }) { Text(OrderText.status(status)) }
}
