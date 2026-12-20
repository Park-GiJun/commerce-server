package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.DisplayProduct
import com.gijun.commerce.client.web.feature.common.ProductCard
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Ul

@Composable
fun ProductShelf(
    products: List<DisplayProduct>,
    headingLevel: Int,
) {
    Ul({ classes("product-grid", "shelf") }) {
        products.forEach { product ->
            Li { ProductCard(product.productId, product.name, product.price, product.imageUrl, headingLevel) }
        }
    }
}
