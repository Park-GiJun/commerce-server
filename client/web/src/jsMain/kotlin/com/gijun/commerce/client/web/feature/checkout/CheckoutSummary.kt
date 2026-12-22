package com.gijun.commerce.client.web.feature.checkout

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.OrderAmounts
import com.gijun.commerce.client.core.text.CartText
import com.gijun.commerce.client.core.text.CheckoutText
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.ui.AmountSummary
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.FormError
import org.jetbrains.compose.web.dom.Aside
import org.jetbrains.compose.web.dom.Div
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
        attr("aria-label", SalesText.TOTAL_AMOUNT)
    }) {
        H2({ classes("card-title") }) { Text(SalesText.TOTAL_AMOUNT) }
        AmountSummary(
            amounts.itemsAmount,
            amounts.shippingFee,
            amounts.totalAmount,
            shippingHint = SalesText.freeShippingHint(amounts),
            shippingProgress = OrderAmounts.freeShippingPercent(amounts.itemsAmount),
        )
        Div({
            id(SUBMIT_ERROR_ID)
            classes("checkout-errors")
        }) {
            if (!amounts.withinLimit) {
                P({
                    classes("ds-field-error")
                    attr("role", "alert")
                }) { Text(SalesText.amountLimit) }
            }
            FormError(failure)
        }
        Button(
            CheckoutText.orderButton(amounts.totalAmount),
            ButtonVariant.Primary,
            block = true,
            enabled = amounts.withinLimit,
            submit = true,
            extraClass = "ds-button-lg",
            busy = busy,
            describedBy = SUBMIT_ERROR_ID,
        )
        P({ classes("cart-hint") }) { Text(SalesText.orderSteps) }
        Button(CartText.BACK, ButtonVariant.Secondary, block = true) { Router.go(Route.CART_URL) }
    }
}
