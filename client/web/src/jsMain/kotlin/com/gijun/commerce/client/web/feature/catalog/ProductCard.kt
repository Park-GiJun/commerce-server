package com.gijun.commerce.client.web.feature.catalog

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.web.feature.common.Price
import com.gijun.commerce.client.web.feature.common.Thumb
import com.gijun.commerce.client.web.ui.AppLink
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private const val PATH_SEPARATOR = " › "
private const val CARD_ID_PREFIX = "product-card-"

fun productCardId(productId: String): String = CARD_ID_PREFIX + productId

@Composable
fun ProductCard(
    product: Product,
    tree: List<Category>,
) {
    val category = CategoryTree.path(tree, product.categoryId).drop(1).joinToString(PATH_SEPARATOR) { it.name }
    val shipping = SalesText.shippingFee(product.price)
    AppLink(Route.productUrl(product.productId), "product-card", id = productCardId(product.productId)) {
        Thumb(product.imageUrl, "product-card-image")
        Div({ classes("product-card-body") }) {
            if (category.isNotEmpty()) P({ classes("product-card-category") }) { Text(category) }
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
