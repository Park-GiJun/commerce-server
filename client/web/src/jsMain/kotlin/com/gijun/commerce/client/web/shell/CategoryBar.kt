package com.gijun.commerce.client.web.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.core.text.ShellText
import com.gijun.commerce.client.web.app.CategoryMenu
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Icon
import com.gijun.commerce.client.web.ui.Spinner
import com.gijun.commerce.client.web.ui.StateBlock
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button as HtmlButton
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

private const val CATEGORY_PANEL_ID = "category-panel"
private const val CATEGORY_PANEL = "category-panel"
const val CATEGORY_BUTTON = "category-all"
const val CATEGORY_SCOPE = ".$CATEGORY_BUTTON, .$CATEGORY_PANEL"

@Composable
fun CategoryBar(
    route: Route,
    open: Boolean,
    onToggle: () -> Unit,
    onClose: () -> Unit,
    end: @Composable () -> Unit,
) {
    val tree = CategoryMenu.tree
    val load = CategoryMenu.load
    val scope = rememberCoroutineScope()
    val retry: () -> Unit = { scope.launch { CategoryMenu.refresh() } }
    val currentLarge = (route as? Route.Category)?.let { CategoryTree.path(tree, it.categoryId).firstOrNull() }
    Div({ classes("category-bar") }) {
        Div({ classes("category-bar-inner") }) {
            HtmlButton({
                classes(CATEGORY_BUTTON)
                type(ButtonType.Button)
                attr("aria-expanded", open.toString())
                attr("aria-controls", CATEGORY_PANEL_ID)
                onClick { onToggle() }
            }) {
                Icon("list-tree")
                Span { Text(ShellText.ALL_CATEGORIES) }
                Icon(if (open) "chevron-up" else "chevron-down")
            }
            if (open) CategoryPanel(tree, load, retry, onClose)
            Nav({
                classes("category-links")
                attr("aria-label", ShellText.LARGE_CATEGORIES)
            }) {
                tree.forEach { large ->
                    AppLink(
                        Route.categoryUrl(large.categoryId),
                        "category-link",
                        current = large.categoryId == currentLarge?.categoryId,
                    ) { Text(large.name) }
                }
            }
            if (tree.isEmpty() && load is Load.Failed) {
                Div({
                    classes("category-links-state")
                    attr("role", "alert")
                }) {
                    Span { Text(ShellText.CATEGORIES_FAILED) }
                    Button(ErrorText.RETRY, ButtonVariant.Ghost, icon = "refresh-cw", small = true) { retry() }
                }
            }
            end()
        }
    }
}

@Composable
private fun CategoryPanel(
    tree: List<Category>,
    load: Load<List<Category>>,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    Nav({
        id(CATEGORY_PANEL_ID)
        classes(CATEGORY_PANEL)
        attr("aria-label", ShellText.ALL_CATEGORIES)
        onClick { event -> if (event.target.asDynamic().closest("a") != null) onClose() }
    }) {
        when {
            tree.isNotEmpty() -> CategoryGroups(tree)
            load is Load.Failed ->
                StateBlock("circle-alert", ShellText.CATEGORIES_FAILED, load.message, danger = true) {
                    Button(ErrorText.RETRY, ButtonVariant.Secondary, icon = "refresh-cw") { onRetry() }
                }
            load is Load.Loading -> Div({ classes("state") }) { Spinner(ShellText.CATEGORIES_LOADING) }
            else -> P({ classes("state") }) { Text(ShellText.CATEGORIES_EMPTY) }
        }
    }
}

@Composable
private fun CategoryGroups(tree: List<Category>) {
    Div({ classes("category-panel-inner") }) {
        tree.forEach { large ->
            Div({ classes("category-group") }) {
                AppLink(Route.categoryUrl(large.categoryId), "category-group-title") { Text(large.name) }
                large.children.forEach { middle ->
                    AppLink(Route.categoryUrl(middle.categoryId), "category-middle") { Text(middle.name) }
                    Ul({ classes("category-leaves") }) {
                        middle.children.forEach { leaf ->
                            Li { AppLink(Route.categoryUrl(leaf.categoryId), "category-leaf") { Text(leaf.name) } }
                        }
                    }
                }
            }
        }
    }
}
