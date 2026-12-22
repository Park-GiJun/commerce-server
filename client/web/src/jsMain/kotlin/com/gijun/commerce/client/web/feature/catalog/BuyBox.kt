package com.gijun.commerce.client.web.feature.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.CartRules
import com.gijun.commerce.client.core.rule.OrderAmounts
import com.gijun.commerce.client.core.text.CartText
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.CartBadge
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.app.Session
import com.gijun.commerce.client.web.feature.common.QuantityStepper
import com.gijun.commerce.client.web.ui.AmountRow
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.toast
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private class Pressed {
    var invalid = false
}

@Composable
fun BuyBox(product: Product) {
    var quantity by remember(product.productId) { mutableStateOf(1L) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember(product.productId) { mutableStateOf<String?>(null) }
    var invalid by remember(product.productId) { mutableStateOf(false) }
    var rejected by remember(product.productId) { mutableStateOf(false) }
    val pressed = remember { Pressed() }
    val scope = rememberCoroutineScope()
    val lineAmount = OrderAmounts.lineAmount(product.price, quantity)

    Section({
        classes("card", "buy-box")
        attr("aria-label", ShopText.BUY)
        onMouseDown { pressed.invalid = invalid }
        onKeyDown { pressed.invalid = false }
        onClick { pressed.invalid = false }
    }) {
        H2({ classes("sr-only") }) { Text(ShopText.BUY) }
        AmountRow(ShopText.PRICE, Format.won(product.price))
        Div({ classes("amount-row") }) {
            Span({ classes("amount-label") }) { Text(ShopText.QUANTITY) }
            QuantityStepper(quantity, ShopText.QUANTITY, live = true, onInvalid = { invalid = it }) {
                quantity = it
                rejected = false
            }
        }
        AmountRow(SalesText.SHIPPING_FEE, SalesText.shippingFee(lineAmount))
        AmountRow(SalesText.ITEMS_AMOUNT, Format.won(lineAmount), total = true)
        Button(
            ShopText.ADD_TO_CART,
            ButtonVariant.Primary,
            icon = "shopping-cart",
            block = true,
            extraClass = "ds-button-lg",
            busy = busy,
        ) {
            rejected = invalid || pressed.invalid
            if (rejected) return@Button
            if (!Session.isSignedIn) {
                Router.goLogin()
                return@Button
            }
            scope.launch {
                busy = true
                try {
                    val held =
                        Backend.api
                            .cart()
                            .lines
                            .firstOrNull { it.productId == product.productId }
                            ?.quantity ?: 0L
                    val next = CartRules.quantityAfterAdd(held, quantity)
                    val cart = Backend.api.setCartLine(product.productId, next)
                    CartBadge.show(cart.lines.size)
                    notice = SalesText.added(next, capped = next < held + quantity)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    notice = null
                    toast(ErrorText.of(e), Tone.Danger)
                } finally {
                    busy = false
                }
            }
        }
        Button(CartText.VIEW, ButtonVariant.Secondary, block = true) { Router.go(Route.CART_URL) }
        P({
            classes("buy-notice")
            attr("role", "status")
        }) {
            Text(
                when {
                    rejected -> SalesText.quantityRange
                    else -> notice ?: if (Session.isSignedIn) "" else ShopText.SIGN_IN_TO_ADD
                },
            )
        }
    }
}
