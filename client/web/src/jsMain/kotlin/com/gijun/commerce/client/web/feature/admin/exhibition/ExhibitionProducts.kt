package com.gijun.commerce.client.web.feature.admin.exhibition

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.gijun.commerce.client.core.model.AdminExhibition
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.web.feature.admin.PanelHint
import com.gijun.commerce.client.web.feature.common.Price
import com.gijun.commerce.client.web.feature.common.Thumb
import com.gijun.commerce.client.web.platform.awaitNextFrame
import com.gijun.commerce.client.web.ui.IconButton
import com.gijun.commerce.client.web.ui.dsObject
import kotlinx.browser.document
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Ol
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.w3c.dom.HTMLElement

private const val TITLE_ID = "exhibition-products-title"

@Composable
fun ExhibitionProducts(
    exhibition: AdminExhibition,
    onClose: () -> Unit,
) {
    LaunchedEffect(exhibition.exhibitionId) {
        awaitNextFrame()
        val title = document.getElementById(TITLE_ID).unsafeCast<HTMLElement?>() ?: return@LaunchedEffect
        title.asDynamic().closest("section").scrollIntoView(dsObject("block" to "nearest"))
        title.asDynamic().focus(dsObject("preventScroll" to true))
    }
    Section({
        classes("card", "exhibition-products")
        attr("aria-labelledby", TITLE_ID)
    }) {
        Div({ classes("card-head") }) {
            H2({
                id(TITLE_ID)
                classes("card-title")
                attr("tabindex", "-1")
            }) { Text(AdminLabelText.productsOf(exhibition.title, DisplayText.productCount(exhibition.productCount))) }
            IconButton("x", AdminText.actionOn(exhibition.title, "${AdminText.SHOW_PRODUCTS} ${AdminText.CLOSE}")) { onClose() }
        }
        if (exhibition.description.isNotEmpty()) PanelHint(exhibition.description)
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
