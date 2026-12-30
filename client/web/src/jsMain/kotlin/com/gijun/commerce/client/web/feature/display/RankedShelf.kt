package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.RankedProduct
import com.gijun.commerce.client.web.feature.common.ProductCard
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Ol

@Composable
fun RankedShelf(
    ranked: List<RankedProduct>,
    headingLevel: Int,
) {
    Ol({ classes("product-grid", "shelf") }) {
        ranked.forEach { row ->
            val product = row.product
            Li {
                ProductCard(product.productId, product.name, product.price, product.imageUrl, headingLevel) { RankMark(row.rank) }
            }
        }
    }
}
