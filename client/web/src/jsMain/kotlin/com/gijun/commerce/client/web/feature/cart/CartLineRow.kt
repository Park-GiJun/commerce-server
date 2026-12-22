package com.gijun.commerce.client.web.feature.cart

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.model.CartLine
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.CartText
import com.gijun.commerce.client.web.feature.common.QuantityStepper
import com.gijun.commerce.client.web.feature.common.Thumb
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Icon
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button as HtmlButton
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun CartLineRow(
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
        QuantityStepper(line.quantity, CartText.quantityLabel(line.name)) { onQuantity(it) }
    }
    Span({ classes("cart-line-amount") }) { Text(Format.won(line.lineAmount)) }
    HtmlButton({
        classes("ds-button", "ds-button-ghost", "ds-button-icon", "cart-line-remove")
        type(ButtonType.Button)
        attr("aria-label", CartText.removeLabel(line.name))
        onClick { onRemove() }
    }) { Icon("trash-2") }
}
