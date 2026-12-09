package com.gijun.commerce.client.web.feature.catalog

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.nav.ListParams
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.web.ui.AppLink
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.Text

@Composable
fun CategoryChips(
    options: List<Category>,
    currentId: String?,
    params: ListParams,
) {
    if (options.isEmpty()) return
    Nav({
        classes("chips")
        attr("aria-label", "분류 좁히기")
    }) {
        options.forEach { option ->
            AppLink(
                Route.categoryUrl(option.categoryId) + params.toSearch(),
                "chip",
                current = option.categoryId == currentId,
            ) { Text(option.name) }
        }
    }
}
