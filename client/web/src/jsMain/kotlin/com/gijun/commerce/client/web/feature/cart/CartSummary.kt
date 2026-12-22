package com.gijun.commerce.client.web.feature.cart

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.Cart
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.OrderAmounts
import com.gijun.commerce.client.core.text.CartText
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.ui.AmountSummary
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import org.jetbrains.compose.web.dom.Aside
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

@Composable
fun CartSummary(cart: Cart) {
    val amounts = OrderAmounts.of(cart)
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
        if (!amounts.withinLimit) {
            P({
                classes("ds-field-error")
                attr("role", "alert")
            }) { Text(SalesText.amountLimit) }
        }
        Button(
            CartText.ORDER,
            ButtonVariant.Primary,
            icon = "receipt",
            block = true,
            enabled = amounts.withinLimit,
            extraClass = "ds-button-lg",
        ) { Router.go(Route.CHECKOUT_URL) }
        P({ classes("cart-hint") }) { Text(SalesText.ORDER_WHOLE_CART) }
        Button(CartText.KEEP_SHOPPING, ButtonVariant.Secondary, block = true) { Router.go(Route.PRODUCTS_URL) }
    }
}
