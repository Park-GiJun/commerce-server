package com.gijun.commerce.client.web.feature.order

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.web.feature.common.Thumb
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Card
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

@Composable
fun ShortagesCard(order: Order) {
    Card(OrderText.SHORTAGES, "shortages-card") {
        Ul({ classes("order-lines") }) {
            order.shortages.forEach { shortage ->
                val line = order.lines.firstOrNull { it.productId == shortage.productId }
                Li({ classes("order-line", "shortage-line") }) {
                    Thumb(line?.imageUrl, "order-line-thumb")
                    Div({ classes("order-line-info") }) {
                        AppLink(Route.productUrl(shortage.productId), "order-line-name") { Text(line?.productName ?: shortage.productId) }
                        Span({ classes("order-line-unit", "shortage-detail") }) { Text(OrderText.shortage(shortage, order.rejectReason)) }
                    }
                }
            }
        }
    }
}
