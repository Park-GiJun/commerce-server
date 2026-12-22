package com.gijun.commerce.client.web.feature.order

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.OrderPhase
import com.gijun.commerce.client.core.rule.OrderRules
import com.gijun.commerce.client.core.rule.OrderTone
import com.gijun.commerce.client.core.text.CartText
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Icon
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Text

const val STATUS_NOTE_TITLE_ID = "order-note-title"

private val OrderTone.noteClass: String
    get() =
        when (this) {
            OrderTone.INFO -> "is-info"
            OrderTone.WARNING -> "is-warning"
            OrderTone.DANGER -> "is-danger"
            OrderTone.SUCCESS -> "is-success"
            OrderTone.BRAND -> "is-brand"
            OrderTone.NEUTRAL -> "is-neutral"
        }

private val OrderPhase.icon: String
    get() =
        when (this) {
            OrderPhase.SETTLING -> "loader-circle"
            OrderPhase.REJECTED -> "circle-x"
            OrderPhase.AWAITING_PAYMENT -> "credit-card"
            OrderPhase.OVERDUE, OrderPhase.EXPIRED -> "clock"
            OrderPhase.CANCELLED -> "ban"
            OrderPhase.PAID -> "circle-check"
            OrderPhase.SHIPPED -> "truck"
            OrderPhase.DELIVERED -> "package-check"
        }

@Composable
fun StatusNoteCard(
    order: Order,
    now: Long,
    settlingWaitedMillis: Long,
) {
    val note = OrderText.note(order, now, settlingWaitedMillis)
    val phase = OrderRules.phase(order, now)
    Section({
        classes("card", "order-note", phase.tone.noteClass)
        attr("role", "status")
        attr("aria-live", "polite")
    }) {
        if (phase == OrderPhase.SETTLING) Icon(phase.icon, "ds-icon-xl", "order-note-icon", "spinner-icon") else Icon(phase.icon, "ds-icon-xl", "order-note-icon")
        Div({ classes("order-note-text") }) {
            H2({
                id(STATUS_NOTE_TITLE_ID)
                classes("order-note-title")
                attr("tabindex", "-1")
            }) { Text(note.headline) }
            P({ classes("order-note-detail") }) { Text(note.detail) }
        }
        when (phase) {
            OrderPhase.REJECTED -> Button(CartText.VIEW, ButtonVariant.Primary, icon = "shopping-cart") { Router.go(Route.CART_URL) }
            OrderPhase.CANCELLED, OrderPhase.EXPIRED -> Button(SalesText.BROWSE_PRODUCTS, ButtonVariant.Secondary, icon = "package") { Router.go(Route.PRODUCTS_URL) }
            else -> Unit
        }
    }
}
