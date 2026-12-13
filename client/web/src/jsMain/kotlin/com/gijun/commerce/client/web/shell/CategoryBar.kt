package com.gijun.commerce.client.web.shell

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.web.app.CategoryMenu
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Icon
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button as HtmlButton
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

private const val CATEGORY_PANEL_ID = "category-panel"
const val CATEGORY_BAR = "category-bar"
const val CATEGORY_BUTTON = "category-all"

@Composable
fun CategoryBar(
    route: Route,
    open: Boolean,
    onToggle: () -> Unit,
    end: @Composable () -> Unit,
) {
    val tree = CategoryMenu.tree
    val currentLarge = (route as? Route.Category)?.let { CategoryTree.path(tree, it.categoryId).firstOrNull() }
    Div({ classes(CATEGORY_BAR) }) {
        Div({ classes("category-bar-inner") }) {
            HtmlButton({
                classes(CATEGORY_BUTTON)
                type(ButtonType.Button)
                attr("aria-expanded", open.toString())
                attr("aria-controls", CATEGORY_PANEL_ID)
                onClick { onToggle() }
            }) {
                Icon("list-tree")
                Span { Text("전체 분류") }
                Icon(if (open) "chevron-up" else "chevron-down")
            }
            Nav({
                classes("category-links")
                attr("aria-label", "대분류")
            }) {
                tree.forEach { large ->
                    AppLink(
                        Route.categoryUrl(large.categoryId),
                        "category-link",
                        current = large.categoryId == currentLarge?.categoryId,
                    ) { Text(large.name) }
                }
            }
            end()
        }
        if (open) CategoryPanel(tree)
    }
}

@Composable
private fun CategoryPanel(tree: List<Category>) {
    Nav({
        id(CATEGORY_PANEL_ID)
        classes("category-panel")
        attr("aria-label", "전체 분류")
    }) {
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
}
