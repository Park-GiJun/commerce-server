package com.gijun.commerce.client.web.feature.checkout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.Cart
import com.gijun.commerce.client.core.model.ShippingAddress
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.AddressField
import com.gijun.commerce.client.core.rule.AddressRules
import com.gijun.commerce.client.core.rule.OrderAmounts
import com.gijun.commerce.client.core.text.CheckoutText
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.common.OrderLineRow
import com.gijun.commerce.client.web.platform.newIdempotencyKey
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.rememberSubmitState
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

@Composable
fun CheckoutForm(cart: Cart) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    val form = rememberSubmitState()
    val entered = ShippingAddress(name, phone, address)
    val idempotencyKeys = remember { mutableMapOf<ShippingAddress, String>() }
    val problems = AddressRules.problems(entered)
    val amounts = OrderAmounts.of(cart)

    Form(attrs = {
        classes("cart-layout", "checkout")
        attr("novalidate", "")
        onSubmit { event ->
            event.preventDefault()
            val typed = AddressRules.trimmed(ShippingAddress(name, phone, address))
            val wrong = AddressRules.problems(typed)
            val firstWrong = AddressField.entries.firstOrNull { it in wrong }
            form.submit(firstWrong?.inputId) {
                if (!amounts.withinLimit) return@submit
                val placed = Backend.api.placeOrder(idempotencyKeys.getOrPut(typed) { newIdempotencyKey() }, typed)
                Router.replace(Route.orderUrl(placed.orderId))
            }
        }
    }) {
        Div({ classes("checkout-main") }) {
            Card(CheckoutText.ADDRESS_TITLE, "checkout-address") {
                AddressInput(AddressField.RECIPIENT_NAME, name, InputType.Text, problems[AddressField.RECIPIENT_NAME].takeIf { form.submitted }) {
                    name = it
                }
                AddressInput(AddressField.RECIPIENT_PHONE, phone, InputType.Tel, problems[AddressField.RECIPIENT_PHONE].takeIf { form.submitted }) {
                    phone = it
                }
                AddressInput(AddressField.ADDRESS, address, InputType.Text, problems[AddressField.ADDRESS].takeIf { form.submitted }) {
                    address = it
                }
            }
            Card(OrderText.LINES_TITLE, "order-lines-card") {
                Ul({ classes("order-lines") }) {
                    cart.lines.forEach { line ->
                        Li({ classes("order-line") }) {
                            OrderLineRow(line.productId, line.name, line.imageUrl, line.unitPrice, line.quantity, line.lineAmount)
                        }
                    }
                }
            }
        }
        CheckoutSummary(amounts, form.failure, form.busy)
    }
}
