package com.gijun.commerce.client.web.feature.common

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.text.SalesText
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun ShippingFeeMark(itemsAmount: Long) {
    val shipping = SalesText.shippingFee(itemsAmount)
    if (shipping == SalesText.FREE_SHIPPING) {
        Span({ classes("ds-badge", "ds-badge-success") }) { Text(shipping) }
    } else {
        Span({ classes("product-card-ship") }) { Text(shipping) }
    }
}
