package com.gijun.commerce.client.web.feature.checkout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.model.Cart
import com.gijun.commerce.client.core.model.ShippingAddress
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.AddressField
import com.gijun.commerce.client.core.rule.AddressProblem
import com.gijun.commerce.client.core.rule.AddressRules
import com.gijun.commerce.client.core.rule.OrderAmounts
import com.gijun.commerce.client.core.text.CheckoutText
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.common.AmountRow
import com.gijun.commerce.client.web.feature.order.OrderLineRow
import com.gijun.commerce.client.web.platform.newIdempotencyKey
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.rememberLoad
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.browser.document
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.dom.Aside
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Label
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul
import org.w3c.dom.HTMLElement

private const val FIELD_ID_PREFIX = "checkout-"
private const val ERROR_ID_SUFFIX = "-error"
private const val HINT_ID_SUFFIX = "-hint"
private const val SUBMIT_ERROR_ID = "checkout-submit-error"

private val AddressField.inputId: String
    get() =
        FIELD_ID_PREFIX +
            when (this) {
                AddressField.RECIPIENT_NAME -> "name"
                AddressField.RECIPIENT_PHONE -> "phone"
                AddressField.ADDRESS -> "address"
            }

private val AddressField.autocomplete: String
    get() =
        when (this) {
            AddressField.RECIPIENT_NAME -> "name"
            AddressField.RECIPIENT_PHONE -> "tel"
            AddressField.ADDRESS -> "street-address"
        }

@Composable
fun CheckoutPage() {
    val cart = rememberLoad(Unit) { Backend.api.cart() }
    PageHeader("주문서", SalesText.ORDER_WHOLE_CART)
    LoadView(cart, "주문할 상품을 불러오는 중") { current ->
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

@Composable
private fun CheckoutForm(cart: Cart) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val entered = ShippingAddress(name, phone, address)
    val idempotencyKey = remember(AddressRules.trimmed(entered)) { newIdempotencyKey() }
    val problems = AddressRules.problems(entered)
    val amounts = OrderAmounts.of(cart)

    Form(attrs = {
        classes("cart-layout", "checkout")
        attr("novalidate", "")
        onSubmit { event ->
            event.preventDefault()
            submitted = true
            val firstWrong = AddressField.entries.firstOrNull { it in problems }
            if (firstWrong != null) {
                document.getElementById(firstWrong.inputId).unsafeCast<HTMLElement?>()?.focus()
                return@onSubmit
            }
            if (busy || !amounts.withinLimit) return@onSubmit
            scope.launch {
                busy = true
                failure = null
                try {
                    val placed = Backend.api.placeOrder(idempotencyKey, AddressRules.trimmed(entered))
                    Router.replace(Route.orderUrl(placed.orderId))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    failure = ErrorText.of(e)
                } finally {
                    busy = false
                }
            }
        }
    }) {
        Div({ classes("checkout-main") }) {
            Card("배송지", "checkout-address") {
                AddressInput(AddressField.RECIPIENT_NAME, name, InputType.Text, problems[AddressField.RECIPIENT_NAME].takeIf { submitted }) {
                    name = it
                }
                AddressInput(AddressField.RECIPIENT_PHONE, phone, InputType.Tel, problems[AddressField.RECIPIENT_PHONE].takeIf { submitted }) {
                    phone = it
                }
                AddressInput(AddressField.ADDRESS, address, InputType.Text, problems[AddressField.ADDRESS].takeIf { submitted }) {
                    address = it
                }
            }
            Card("주문 상품", "order-lines-card") {
                Ul({ classes("order-lines") }) {
                    cart.lines.forEach { line ->
                        Li({ classes("order-line") }) {
                            OrderLineRow(line.productId, line.name, line.imageUrl, line.unitPrice, line.quantity, line.lineAmount)
                        }
                    }
                }
            }
        }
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
}

@Composable
private fun AddressInput(
    field: AddressField,
    value: String,
    type: InputType<String>,
    problem: AddressProblem?,
    onValue: (String) -> Unit,
) {
    val errorId = field.inputId + ERROR_ID_SUFFIX
    val hintId = field.inputId + HINT_ID_SUFFIX
    val invalid = problem != null
    Div({ classes("ds-field") }) {
        Label(forId = field.inputId, attrs = { classes("ds-field-label") }) { Text(CheckoutText.label(field)) }
        Input(type) {
            id(field.inputId)
            classes("ds-input")
            attr("autocomplete", field.autocomplete)
            attr("aria-required", "true")
            attr("maxlength", CheckoutText.maxLength(field).toString())
            value(value)
            onInput { onValue(it.value) }
            if (invalid) attr("aria-invalid", "true")
            attr("aria-describedby", if (invalid) "$errorId $hintId" else hintId)
        }
        if (problem != null) {
            Span({
                id(errorId)
                classes("ds-field-error")
            }) { Text(CheckoutText.problem(field, problem)) }
        }
        Span({
            id(hintId)
            classes("ds-field-hint")
        }) { Text(CheckoutText.rule(field)) }
    }
}
