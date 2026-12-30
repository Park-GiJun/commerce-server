package com.gijun.commerce.client.web.feature.common

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.rule.OrderRules
import com.gijun.commerce.client.core.rule.OrderTone
import com.gijun.commerce.client.core.text.OrderText
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private val OrderTone.badgeClass: String?
    get() =
        when (this) {
            OrderTone.INFO -> "ds-badge-info"
            OrderTone.WARNING -> "ds-badge-warning"
            OrderTone.DANGER -> "ds-badge-danger"
            OrderTone.SUCCESS -> "ds-badge-success"
            OrderTone.BRAND -> "ds-badge-brand"
            OrderTone.NEUTRAL -> null
        }

@Composable
fun OrderStatusBadge(
    order: Order,
    now: Long,
) {
    val phase = OrderRules.phase(order, now)
    val tone = phase.tone.badgeClass
    Span({
        classes("ds-badge")
        if (tone != null) classes(tone)
    }) { Text(OrderText.badge(phase)) }
}
