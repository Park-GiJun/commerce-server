package com.gijun.commerce.client.web.feature.admin.exhibition

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.AdminExhibition
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.web.feature.common.Price
import com.gijun.commerce.client.web.feature.common.Thumb
import com.gijun.commerce.client.web.ui.Card
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Ol
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun ExhibitionProducts(exhibition: AdminExhibition) {
    Card("\"${exhibition.title}\"의 ${DisplayText.productCount(exhibition.productCount)}", "exhibition-products") {
        if (exhibition.description.isNotEmpty()) P({ classes("cart-hint") }) { Text(exhibition.description) }
        Ol({ classes("picked-list") }) {
            exhibition.products.forEachIndexed { index, product ->
                Li({ classes("picked-row") }) {
                    Span({ classes("picked-position") }) { Text((index + 1).toString()) }
                    Thumb(product.imageUrl, "picked-thumb")
                    Span({ classes("picked-name") }) { Text(product.name) }
                    Price(product.price, "rank-price")
                }
            }
        }
    }
}
