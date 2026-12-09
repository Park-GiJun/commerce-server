package com.gijun.commerce.client.web.feature.cart

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.Cart
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.CartBadge
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.toast
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.browser.document
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul
import org.w3c.dom.HTMLElement

private const val LINES_TITLE_ID = "cart-lines-title"

@Composable
fun CartPage() {
    var cart by remember { mutableStateOf<Load<Cart>>(Load.Loading) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        val loaded = Load.of { Backend.api.cart() }
        cart = loaded
        if (loaded is Load.Ready) CartBadge.show(loaded.value.lines.size)
    }

    fun change(
        after: () -> Unit = {},
        request: suspend () -> Cart,
    ) {
        if (busy) return
        scope.launch {
            busy = true
            try {
                val next = request()
                cart = Load.Ready(next)
                CartBadge.show(next.lines.size)
                after()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(ErrorText.of(e), Tone.Danger)
            } finally {
                busy = false
            }
        }
    }

    PageHeader("장바구니", SalesText.cartLimits)
    LoadView(cart, "장바구니를 불러오는 중") { current ->
        if (current.lines.isEmpty()) {
            Card {
                StateBlock("shopping-cart", ShopText.EMPTY_CART_TITLE, ShopText.EMPTY_CART_BODY) {
                    Button("상품 보러 가기", ButtonVariant.Primary, icon = "package") { Router.go(Route.PRODUCTS_URL) }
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
                    }) { Text("담은 상품") }
                    Span({ classes("cart-count") }) { Text(SalesText.lineCount(current.lines.size)) }
                }
                Ul({ classes("cart-list") }) {
                    current.lines.forEach { line ->
                        Li({ classes("cart-line") }) {
                            CartLineRow(
                                line = line,
                                onQuantity = { quantity -> change { Backend.api.setCartLine(line.productId, quantity) } },
                                onRemove = {
                                    change(after = {
                                        toast("장바구니에서 뺐습니다", Tone.Info)
                                        document.getElementById(LINES_TITLE_ID).unsafeCast<HTMLElement?>()?.focus()
                                    }) {
                                        Backend.api.removeCartLine(line.productId)
                                        Backend.api.cart()
                                    }
                                },
                            )
                        }
                    }
                }
            }
            CartSummary(current)
        }
    }
}
