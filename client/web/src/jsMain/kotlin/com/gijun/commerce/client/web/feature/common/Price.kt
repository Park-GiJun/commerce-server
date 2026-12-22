package com.gijun.commerce.client.web.feature.common

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.text.ShopText
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun Price(
    amount: Long,
    vararg classNames: String,
) {
    Span({ classes("price", *classNames) }) {
        Text(Format.number(amount))
        Span({ classes("price-unit") }) { Text(ShopText.WON) }
    }
}
