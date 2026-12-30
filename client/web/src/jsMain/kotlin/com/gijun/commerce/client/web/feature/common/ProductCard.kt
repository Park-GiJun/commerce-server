package com.gijun.commerce.client.web.feature.common

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.web.ui.AppLink
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.H3
import org.jetbrains.compose.web.dom.H4
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

private const val HEADING_PAGE = 2
private const val HEADING_AREA = 3

@Composable
fun ProductCard(
    productId: String,
    name: String,
    price: Long,
    imageUrl: String?,
    headingLevel: Int,
    category: String? = null,
    id: String? = null,
    mark: (@Composable () -> Unit)? = null,
) {
    AppLink(Route.productUrl(productId), "product-card", id = id) {
        Thumb(imageUrl, "product-card-image")
        if (mark != null) Div({ classes("product-card-mark") }) { mark() }
        Div({ classes("product-card-body") }) {
            if (!category.isNullOrEmpty()) P({ classes("product-card-category") }) { Text(category) }
            CardName(name, headingLevel)
            Div({ classes("product-card-foot") }) {
                Price(price)
                ShippingFeeMark(price)
            }
        }
    }
}

@Composable
private fun CardName(
    name: String,
    headingLevel: Int,
) {
    when {
        headingLevel <= HEADING_PAGE -> H2({ classes("product-card-name") }) { Text(name) }
        headingLevel == HEADING_AREA -> H3({ classes("product-card-name") }) { Text(name) }
        else -> H4({ classes("product-card-name") }) { Text(name) }
    }
}
