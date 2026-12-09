package com.gijun.commerce.client.web.feature.cart

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.model.Cart
import com.gijun.commerce.client.core.model.CartLine
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.OrderAmounts
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.CartBadge
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.common.AmountRow
import com.gijun.commerce.client.web.feature.common.QuantityStepper
import com.gijun.commerce.client.web.feature.common.Thumb
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.Icon
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.toast
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.browser.document
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Aside
import org.jetbrains.compose.web.dom.Button as HtmlButton
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.P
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
            Summary(current)
        }
    }
}

@Composable
private fun CartLineRow(
    line: CartLine,
    onQuantity: (Long) -> Unit,
    onRemove: () -> Unit,
) {
    Thumb(line.imageUrl, "cart-line-thumb")
    Div({ classes("cart-line-info") }) {
        AppLink(Route.productUrl(line.productId), "cart-line-name") { Text(line.name) }
        Span({ classes("cart-line-unit") }) { Text("${Format.won(line.unitPrice)} × ${line.quantity}") }
    }
    Div({ classes("cart-line-quantity") }) {
        QuantityStepper(line.quantity, "${line.name} 수량") { onQuantity(it) }
    }
    Span({ classes("cart-line-amount") }) { Text(Format.won(line.lineAmount)) }
    HtmlButton({
        classes("ds-button", "ds-button-ghost", "ds-button-icon", "cart-line-remove")
        type(ButtonType.Button)
        attr("aria-label", "${line.name} 빼기")
        onClick { onRemove() }
    }) { Icon("trash-2") }
}

@Composable
private fun Summary(cart: Cart) {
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
