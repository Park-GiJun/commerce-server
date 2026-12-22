package com.gijun.commerce.client.web.feature.catalog

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.nav.ListParams
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.ui.ChipLink
import com.gijun.commerce.client.web.ui.FilterChips
import org.jetbrains.compose.web.dom.Div

@Composable
fun CategoryChips(
    options: List<Category>,
    currentId: String?,
    params: ListParams,
) {
    if (options.isEmpty()) return
    val keep = params.toSearch()
    Div({ classes("chips") }) {
        FilterChips(
            ShopText.NARROW_CATEGORY,
            options.map { ChipLink(it.name, Route.categoryUrl(it.categoryId) + keep, it.categoryId == currentId) },
        )
    }
}
