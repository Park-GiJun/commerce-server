package com.gijun.commerce.client.web.feature.order

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.rule.OrderRules
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.core.text.PaymentText
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.core.text.UiText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.platform.awaitNextFrame
import com.gijun.commerce.client.web.ui.AmountSummary
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.confirm
import com.gijun.commerce.client.web.ui.focusById
import com.gijun.commerce.client.web.ui.toast
import org.jetbrains.compose.web.dom.Aside
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Text

@Composable
fun OrderSide(
    order: Order,
    state: OrderDetailState,
) {
    val now = state.now
    val payable = OrderRules.canPay(order, now)
    val opened = remember(order.orderId, order.status) { payable }
    var cancelling by remember { mutableStateOf(false) }
    Aside({
        classes("card", "order-side")
        attr("aria-label", PaymentText.SECTION)
    }) {
        H2({ classes("card-title") }) { Text(SalesText.TOTAL_AMOUNT) }
        AmountSummary(order.itemsAmount, order.shippingFee, order.totalAmount)
        val deadline = order.paymentDeadlineMillis
        if (order.status == OrderStatus.AWAITING_PAYMENT && deadline != null) PaymentDeadline(order, deadline, now)
        if (payable || (opened && OrderRules.isOverdue(order, now))) PayBox(order, state, open = payable)
        if (OrderRules.canCancel(order.status)) {
            Button(OrderText.CANCEL_TITLE, ButtonVariant.DangerSoft, block = true, enabled = !state.busy, busy = cancelling) {
                state.act(
                    ask = {
                        confirm(
                            title = OrderText.CANCEL_TITLE,
                            message = OrderText.CANCEL_MESSAGE,
                            confirmText = OrderText.CANCEL_CONFIRM,
                            cancelText = UiText.BACK,
                            tone = Tone.Danger,
                        )
                    },
                ) {
                    cancelling = true
                    try {
                        Backend.api.cancelOrder(order.orderId)
                        state.refresh()
                    } finally {
                        cancelling = false
                    }
                    toast(OrderText.CANCELLED, Tone.Info)
                    awaitNextFrame()
                    focusById(STATUS_NOTE_TITLE_ID)
                }
            }
        }
    }
}
