package com.gijun.commerce.client.web.feature.cart

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.model.Cart
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.OrderAmounts
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.ui.AmountRow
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
        attr("aria-label", "결제 금액")
    }) {
        H2({ classes("card-title") }) { Text("결제 금액") }
        AmountRow("상품 금액", Format.won(amounts.itemsAmount))
        AmountRow("배송비", if (amounts.shippingFee == 0L) SalesText.FREE_SHIPPING else Format.won(amounts.shippingFee))
        AmountRow("결제 금액", Format.won(amounts.totalAmount), total = true)
        P({ classes("cart-hint") }) { Text(SalesText.untilFreeShipping(amounts.itemsAmount)) }
        if (!amounts.withinLimit) {
            P({
                classes("ds-field-error")
                attr("role", "alert")
            }) { Text(SalesText.amountLimit) }
        }
        Button(
            "주문하기",
            ButtonVariant.Primary,
            icon = "receipt",
            block = true,
            enabled = amounts.withinLimit,
            extraClass = "ds-button-lg",
        ) { Router.go(Route.CHECKOUT_URL) }
        P({ classes("cart-hint") }) { Text(SalesText.ORDER_WHOLE_CART) }
        Button("쇼핑 계속하기", ButtonVariant.Secondary, block = true) { Router.go(Route.PRODUCTS_URL) }
    }
}
