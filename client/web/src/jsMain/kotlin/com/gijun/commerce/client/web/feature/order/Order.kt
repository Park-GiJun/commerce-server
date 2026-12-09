package com.gijun.commerce.client.web.feature.order

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.contract.ShipmentStatus
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.ProgressStep
import com.gijun.commerce.client.core.rule.StepState
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.core.text.ShipmentText
import com.gijun.commerce.client.web.feature.common.Thumb
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Icon
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Ol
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

val ShipmentStatus.badgeClass: String
    get() =
        when (this) {
            ShipmentStatus.READY -> "ds-badge-info"
            ShipmentStatus.SHIPPED -> "ds-badge-brand"
            ShipmentStatus.DELIVERED -> "ds-badge-success"
        }

private val StepState.className: String
    get() =
        when (this) {
            StepState.DONE -> "is-done"
            StepState.CURRENT -> "is-current"
            StepState.TODO -> "is-todo"
            StepState.STOPPED -> "is-stopped"
        }

private val StepState.icon: String?
    get() =
        when (this) {
            StepState.DONE -> "check"
            StepState.STOPPED -> "x"
            StepState.CURRENT, StepState.TODO -> null
        }

@Composable
fun OrderStatusBadge(status: OrderStatus) {
    Span({ classes("ds-badge", status.badge) }) { Text(OrderText.status(status)) }
}

@Composable
fun ShipmentStatusBadge(status: ShipmentStatus) {
    Span({ classes("ds-badge", status.badgeClass) }) { Text(ShipmentText.status(status)) }
}

@Composable
fun <T> Steps(
    label: String,
    steps: List<ProgressStep<T>>,
    vertical: Boolean = false,
    content: @Composable (ProgressStep<T>) -> Unit,
) {
    Ol({
        classes("steps")
        if (vertical) classes("is-vertical")
        attr("aria-label", label)
    }) {
        steps.forEachIndexed { index, step ->
            Li({
                classes("step", step.state.className)
                if (step.state == StepState.CURRENT || step.state == StepState.STOPPED) attr("aria-current", "step")
            }) {
                Span({ classes("step-mark") }) {
                    val icon = step.state.icon
                    if (icon != null) Icon(icon) else Span({ attr("aria-hidden", "true") }) { Text((index + 1).toString()) }
                }
                Div({ classes("step-body") }) {
                    content(step)
                    Span({ classes("sr-only") }) { Text(" (${OrderText.stepState(step.state)})") }
                }
            }
        }
    }
}

@Composable
fun OrderLineRow(
    productId: String,
    name: String,
    imageUrl: String?,
    unitPrice: Long,
    quantity: Long,
    lineAmount: Long,
) {
    Thumb(imageUrl, "order-line-thumb")
    Div({ classes("order-line-info") }) {
        AppLink(Route.productUrl(productId), "order-line-name") { Text(name) }
        Span({ classes("order-line-unit") }) { Text("${Format.won(unitPrice)} × $quantity") }
    }
    Span({ classes("order-line-amount") }) { Text(Format.won(lineAmount)) }
}

@Composable
fun Field(
    term: String,
    value: String,
    mono: Boolean = false,
) {
    Div({ classes("field-row") }) {
        Span({ classes("field-term") }) { Text(term) }
        Span({
            classes("field-value")
            if (mono) classes("is-mono")
        }) { Text(value) }
    }
}
