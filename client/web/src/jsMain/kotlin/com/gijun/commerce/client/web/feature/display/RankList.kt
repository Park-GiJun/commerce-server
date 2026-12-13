package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.RankedProduct
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.web.feature.common.Price
import com.gijun.commerce.client.web.feature.common.Thumb
import com.gijun.commerce.client.web.ui.AppLink
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Ol
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun RankList(
    ranked: List<RankedProduct>,
    vararg classNames: String,
) {
    Ol({ classes("rank-list", *classNames) }) {
        ranked.forEach { row ->
            Li {
                AppLink(Route.productUrl(row.product.productId), "rank-row") {
                    RankMark(row.rank)
                    Thumb(row.product.imageUrl, "rank-thumb")
                    Span({ classes("rank-name") }) { Text(row.product.name) }
                    Price(row.product.price, "rank-price")
                }
            }
        }
    }
}
