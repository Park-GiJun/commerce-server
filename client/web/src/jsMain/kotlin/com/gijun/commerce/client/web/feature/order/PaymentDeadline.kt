package com.gijun.commerce.client.web.feature.order

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.rule.OrderRules
import com.gijun.commerce.client.core.rule.PaymentWindow
import com.gijun.commerce.client.core.text.PaymentText
import com.gijun.commerce.client.web.platform.formatDateTime
import com.gijun.commerce.client.web.ui.Field
import com.gijun.commerce.client.web.ui.Icon
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun PaymentDeadline(
    order: Order,
    deadline: Long,
    now: Long,
) {
    Div({ classes("deadline") }) {
        Field("결제 시한", formatDateTime(deadline))
        if (OrderRules.isOverdue(order, now)) {
            P({
                classes("ds-field-error")
                attr("role", "alert")
            }) { Text(PaymentText.OVERDUE) }
        } else {
            Span({
                classes("deadline-remaining")
                attr("role", "timer")
            }) {
                Icon("timer")
                Span { Text(PaymentText.remaining(PaymentWindow.remainingMillis(now, deadline))) }
            }
        }
    }
}
