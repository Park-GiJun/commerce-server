package com.gijun.commerce.client.web.feature.cart

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.CartText
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.Icon
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.ToastAction
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.focusSoon
import com.gijun.commerce.client.web.ui.toast
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

private const val LINES_TITLE_ID = "cart-lines-title"
private const val EMPTY_ACTION_ID = "cart-empty-action"

@Composable
fun CartPage() {
    val state = rememberCartState()
    val scope = rememberCoroutineScope()
    val undoToasts = remember { mutableListOf<() -> Unit>() }
    DisposableEffect(Unit) { onDispose { undoToasts.forEach { it() } } }

    PageHeader(CartText.TITLE, SalesText.cartLimits)
    LoadView(state.cart, CartText.LOADING, onRetry = state::retry) { current ->
        if (current.lines.isEmpty()) {
            Card {
                StateBlock("shopping-cart", ShopText.EMPTY_CART_TITLE, ShopText.EMPTY_CART_BODY) {
                    AppLink(Route.PRODUCTS_URL, "ds-button", id = EMPTY_ACTION_ID) {
                        Icon("package")
                        Span { Text(SalesText.BROWSE_PRODUCTS) }
                    }
                }
            }
            return@LoadView
        }
        Div({ classes("cart-layout") }) {
            Section({
                classes("card", "cart-lines")
                attr("aria-labelledby", LINES_TITLE_ID)
            }) {
                Div({ classes("card-head") }) {
                    H2({
                        id(LINES_TITLE_ID)
                        classes("card-title")
                        attr("tabindex", "-1")
                    }) { Text(CartText.LINES_TITLE) }
                    Span({ classes("cart-count") }) { Text(SalesText.lineCount(current.lines.size)) }
                }
                Ul({ classes("cart-list") }) {
                    current.lines.forEach { line ->
                        key(line.productId) {
                            Li({
                                classes("cart-line")
                                if (state.isBusy(line.productId)) attr("aria-busy", "true")
                            }) {
                                CartLineRow(
                                    line = line,
                                    onQuantity = { quantity -> state.setQuantity(line.productId, quantity) },
                                    onRemove = {
                                        state.remove(line.productId) { removed, empty ->
                                            val undo =
                                                removed?.let {
                                                    ToastAction(CartText.UNDO) {
                                                        state.restore(it) {
                                                            toast(CartText.RESTORED, Tone.Success)
                                                            scope.focusSoon(LINES_TITLE_ID)
                                                        }
                                                    }
                                                }
                                            undoToasts += toast(SalesText.REMOVED_FROM_CART, Tone.Info, undo)
                                            scope.focusSoon(if (empty) EMPTY_ACTION_ID else LINES_TITLE_ID)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
            CartSummary(current)
        }
    }
}
