package com.gijun.commerce.client.web.feature.checkout

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.OrderAmounts
import com.gijun.commerce.client.core.text.CheckoutText
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.ui.AmountRow
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import org.jetbrains.compose.web.dom.Aside
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

private const val SUBMIT_ERROR_ID = "checkout-submit-error"

@Composable
fun CheckoutSummary(
    amounts: OrderAmounts,
    failure: String?,
    busy: Boolean,
) {
    Aside({
        classes("card", "cart-summary")
        attr("aria-label", "결제 금액")
    }) {
        H2({ classes("card-title") }) { Text("결제 금액") }
        AmountRow("상품 금액", Format.won(amounts.itemsAmount))
        AmountRow("배송비", if (amounts.shippingFee == 0L) SalesText.FREE_SHIPPING else Format.won(amounts.shippingFee))
        AmountRow("결제 금액", Format.won(amounts.totalAmount), total = true)
        if (!amounts.withinLimit) {
            P({
                classes("ds-field-error")
                attr("role", "alert")
            }) { Text(SalesText.amountLimit) }
        }
        P({
            id(SUBMIT_ERROR_ID)
            classes("ds-field-error", "form-error")
            attr("role", "alert")
        }) { Text(failure.orEmpty()) }
        Button(
            CheckoutText.orderButton(amounts.totalAmount),
            ButtonVariant.Primary,
            block = true,
            enabled = amounts.withinLimit && !busy,
            submit = true,
            extraClass = "ds-button-lg",
        )
        P({ classes("cart-hint") }) { Text(SalesText.orderSteps) }
        Button("장바구니로 돌아가기", ButtonVariant.Secondary, block = true) { Router.go(Route.CART_URL) }
    }
}
