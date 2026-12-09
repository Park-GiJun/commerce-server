package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.DisplayProduct
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.web.feature.common.Price
import com.gijun.commerce.client.web.feature.common.Thumb
import com.gijun.commerce.client.web.ui.AppLink
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

@Composable
fun ProductShelf(
    products: List<DisplayProduct>,
    ranks: List<Int>? = null,
) {
    Ul({ classes("product-grid", "shelf") }) {
        products.forEachIndexed { index, product -> Li { ShelfCard(product, ranks?.getOrNull(index)) } }
    }
}

@Composable
private fun ShelfCard(
    product: DisplayProduct,
    rank: Int?,
) {
    val shipping = SalesText.shippingFee(product.price)
    AppLink(Route.productUrl(product.productId), "product-card") {
        Div({ classes("shelf-image") }) {
            Thumb(product.imageUrl, "product-card-image")
            if (rank != null) RankMark(rank)
        }
        Div({ classes("product-card-body") }) {
            P({ classes("product-card-name") }) { Text(product.name) }
            Div({ classes("product-card-foot") }) {
                Price(product.price)
                if (shipping == SalesText.FREE_SHIPPING) {
                    Span({ classes("ds-badge", "ds-badge-success") }) { Text(shipping) }
                } else {
                    Span({ classes("product-card-ship") }) { Text(shipping) }
                }
            }
        }
    }
}
