package com.gijun.commerce.client.web.feature.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.CartRules
import com.gijun.commerce.client.core.rule.OrderAmounts
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.CartBadge
import com.gijun.commerce.client.web.app.CategoryMenu
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.app.Session
import com.gijun.commerce.client.web.feature.common.AmountRow
import com.gijun.commerce.client.web.feature.common.Breadcrumb
import com.gijun.commerce.client.web.feature.common.Price
import com.gijun.commerce.client.web.feature.common.QuantityStepper
import com.gijun.commerce.client.web.feature.common.Thumb
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.rememberLoad
import com.gijun.commerce.client.web.ui.toast
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

@Composable
fun ProductPage(productId: String) {
    val product = rememberLoad(productId) { Backend.api.product(productId) }
    LoadView(product, "상품을 불러오는 중") { found ->
        Breadcrumb(CategoryTree.path(CategoryMenu.tree, found.categoryId), found.name)
        Div({ classes("product-detail") }) {
            Thumb(found.imageUrl, "product-image")
            Section({ classes("card", "product-head") }) {
                P({ classes("product-number") }) { Text("상품 번호 ${found.productId}") }
                H1({ classes("product-name") }) { Text(found.name) }
                P({ classes("product-description") }) { Text(found.description) }
            }
            BuyBox(found)
            Card("배송 · 주문 안내", "product-guide") {
                Ul({ classes("guide-list") }) {
                    Li { Text(SalesText.shippingRule) }
                    Li { Text(SalesText.cartLimits) }
                    Li { Text(SalesText.paymentWindow) }
                }
            }
        }
    }
}

@Composable
private fun BuyBox(product: Product) {
    var quantity by remember(product.productId) { mutableStateOf(1L) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember(product.productId) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val lineAmount = OrderAmounts.lineAmount(product.price, quantity)

    Section({
        classes("card", "buy-box")
        attr("aria-label", "구매")
    }) {
        H2({ classes("sr-only") }) { Text("구매") }
        Price(product.price, "price-lg")
        AmountRow("배송비", SalesText.shippingFee(lineAmount))
        Div({ classes("amount-row") }) {
            Span({ classes("amount-label") }) { Text("수량") }
            QuantityStepper(quantity, "수량", live = true) { quantity = it }
        }
        AmountRow("상품 금액", Format.won(lineAmount), total = true)
        Button("장바구니 담기", ButtonVariant.Primary, icon = "shopping-cart", block = true, extraClass = "ds-button-lg") {
            if (busy) return@Button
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
                    val message = SalesText.added(next, capped = next < held + quantity)
                    notice = message
                    toast(message, Tone.Success)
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
        Button("장바구니 보기", ButtonVariant.Secondary, block = true) { Router.go(Route.CART_URL) }
        P({
            classes("buy-notice")
            attr("role", "status")
        }) { Text(notice ?: if (Session.isSignedIn) "" else "담으려면 로그인이 필요합니다.") }
    }
}
