package com.gijun.commerce.client.web.feature.common

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.web.ui.AppLink
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun OrderLineRow(
    productId: String,
    name: String,
    imageUrl: String?,
    unitPrice: Long,
    quantity: Long,
    lineAmount: Long,
) {
    Thumb(imageUrl, "order-line-thumb")
    Div({ classes("order-line-info") }) {
        AppLink(Route.productUrl(productId), "order-line-name") { Text(name) }
        Span({ classes("order-line-unit") }) { Text("${Format.won(unitPrice)} × $quantity") }
    }
    Span({ classes("order-line-amount") }) { Text(Format.won(lineAmount)) }
}
