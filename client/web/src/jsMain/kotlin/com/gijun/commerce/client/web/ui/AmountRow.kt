package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.core.text.UiText
import org.jetbrains.compose.web.css.percent
import org.jetbrains.compose.web.css.width
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun AmountRow(
    label: String,
    value: String,
    total: Boolean = false,
) {
    Div({
        classes("amount-row")
        if (total) classes("is-total")
    }) {
        Span({ classes("amount-label") }) { Text(label) }
        Span({ classes("amount-value") }) { Text(value) }
    }
}

@Composable
fun AmountSummary(
    itemsAmount: Long,
    shippingFee: Long,
    totalAmount: Long,
    shippingHint: String? = null,
    shippingProgress: Int = 0,
) {
    AmountRow(UiText.ITEMS_AMOUNT, Format.won(itemsAmount))
    AmountRow(UiText.SHIPPING_FEE, if (shippingFee == 0L) SalesText.FREE_SHIPPING else Format.won(shippingFee))
    if (shippingHint != null) {
        Div({ classes("amount-hint") }) {
            P({ classes("amount-hint-text") }) {
                Icon("truck")
                Span { Text(shippingHint) }
            }
            Div({
                classes("amount-progress")
                attr("aria-hidden", "true")
            }) {
                Span({
                    classes("amount-progress-bar")
                    style { width(shippingProgress.percent) }
                })
            }
        }
    }
    AmountRow(UiText.TOTAL_AMOUNT, Format.won(totalAmount), total = true)
}
