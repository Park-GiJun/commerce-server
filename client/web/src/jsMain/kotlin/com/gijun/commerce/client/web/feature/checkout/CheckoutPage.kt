package com.gijun.commerce.client.web.feature.checkout

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.rememberLoad
import com.gijun.commerce.client.web.ui.rememberRetry

@Composable
fun CheckoutPage() {
    val retry = rememberRetry()
    val cart = rememberLoad(retry.turn) { Backend.api.cart() }
    PageHeader("주문서", SalesText.ORDER_WHOLE_CART)
    LoadView(cart, "주문할 상품을 불러오는 중", onRetry = retry::again) { current ->
        if (current.lines.isEmpty()) {
            Card {
                StateBlock("shopping-cart", ShopText.EMPTY_CHECKOUT_TITLE, ShopText.EMPTY_CHECKOUT_BODY) {
                    Button("상품 보러 가기", ButtonVariant.Primary, icon = "package") { Router.go(Route.PRODUCTS_URL) }
                }
            }
            return@LoadView
        }
        CheckoutForm(current)
    }
}
