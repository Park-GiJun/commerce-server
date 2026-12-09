package com.gijun.commerce.client.web.feature.order

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.rule.OrderRules
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.ui.AmountRow
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.confirm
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
    Aside({
        classes("card", "order-side")
        attr("aria-label", "결제")
    }) {
        H2({ classes("card-title") }) { Text("결제 금액") }
        AmountRow("상품 금액", Format.won(order.itemsAmount))
        AmountRow("배송비", if (order.shippingFee == 0L) SalesText.FREE_SHIPPING else Format.won(order.shippingFee))
        AmountRow("결제 금액", Format.won(order.totalAmount), total = true)
        val deadline = order.paymentDeadlineMillis
        if (order.status == OrderStatus.AWAITING_PAYMENT && deadline != null) PaymentDeadline(order, deadline, now)
        if (OrderRules.canPay(order, now)) PayBox(order) { state.act { state.refresh() } }
        if (OrderRules.canCancel(order.status)) {
            Button("주문 취소", ButtonVariant.DangerSoft, block = true, enabled = !state.busy) {
                state.act {
                    val agreed =
                        confirm(
                            title = "주문 취소",
                            message = "이 주문을 취소할까요? 잡아 둔 재고가 풀리고 되돌릴 수 없습니다.",
                            confirmText = "주문 취소",
                            cancelText = "돌아가기",
                            tone = Tone.Danger,
                        )
                    if (agreed) {
                        Backend.api.cancelOrder(order.orderId)
                        state.refresh()
                        toast("주문을 취소했습니다", Tone.Info)
                    }
                }
            }
        }
    }
}
