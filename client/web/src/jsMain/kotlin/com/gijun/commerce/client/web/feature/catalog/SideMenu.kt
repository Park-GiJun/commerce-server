package com.gijun.commerce.client.web.feature.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.nav.ListParams
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.core.text.ShellText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.CategoryMenu
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Spinner
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

@Composable
fun SideMenu(
    tree: List<Category>,
    path: List<Category>,
    params: ListParams,
    categoryId: String?,
) {
    val large = path.firstOrNull()
    val currentId = path.lastOrNull()?.categoryId
    val keep = params.toSearch()
    Nav({
        classes("side-menu")
        attr("aria-label", ShopText.CATEGORY_NAV)
    }) {
        AppLink(Route.PRODUCTS_URL + keep, "side-all", current = categoryId == null) { Text(ShopText.ALL_PRODUCTS) }
        if (tree.isEmpty()) SideState()
        (if (large == null) tree else listOf(large)).forEach { top ->
            AppLink(Route.categoryUrl(top.categoryId) + keep, "side-large", current = top.categoryId == currentId) {
                Text(top.name)
            }
            Ul({ classes("side-list") }) {
                top.children.forEach { middle ->
                    Li {
                        AppLink(
                            Route.categoryUrl(middle.categoryId) + keep,
                            "side-middle",
                            current = middle.categoryId == currentId,
                        ) { Text(middle.name) }
                        if (large != null) {
                            Ul({ classes("side-list", "side-leaves") }) {
                                middle.children.forEach { leaf ->
                                    Li {
                                        AppLink(
                                            Route.categoryUrl(leaf.categoryId) + keep,
                                            "side-leaf",
                                            current = leaf.categoryId == currentId,
                                        ) { Text(leaf.name) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SideState() {
    val scope = rememberCoroutineScope()
    when (CategoryMenu.load) {
        is Load.Loading -> Div({ classes("side-state") }) { Spinner(ShellText.CATEGORIES_LOADING) }
        is Load.Failed ->
            Div({
                classes("side-state")
                attr("role", "alert")
            }) {
                Span { Text(ShellText.CATEGORIES_FAILED) }
                Button(ErrorText.RETRY, ButtonVariant.Ghost, icon = "refresh-cw", small = true) {
                    scope.launch { CategoryMenu.refresh() }
                }
            }
        is Load.Ready -> Unit
    }
}
