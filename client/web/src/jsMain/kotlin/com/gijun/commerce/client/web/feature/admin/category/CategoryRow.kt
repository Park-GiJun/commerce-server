package com.gijun.commerce.client.web.feature.admin.category

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.contract.CategoryStatus
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.rule.CategoryRules
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.IconButton
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private const val DEPTH_ROOT = 1
private const val DEPTH_MIDDLE = 2
private const val DEPTH_LEAF = 3

fun renameButtonId(categoryId: String): String = "category-rename-$categoryId"

@Composable
fun CategoryRow(
    category: Category,
    picked: Boolean,
    actions: CategoryActions,
) {
    Div({
        classes("tree-row")
        if (picked) classes("is-picked")
        if (category.status == CategoryStatus.INACTIVE) classes("is-inactive")
        attr("data-depth", category.depth.toString())
    }) {
        Span({ classes("tree-name") }) { Text(category.name) }
        Span({ classes("tree-id") }) { Text(category.categoryId) }
        if (category.depth == DEPTH_ROOT) {
            Span({ classes("tree-count") }) {
                Text(
                    AdminText.childCounts(
                        CategoryTree.countBelow(category, DEPTH_MIDDLE),
                        CategoryTree.countBelow(category, DEPTH_LEAF),
                    ),
                )
            }
        }
        if (category.status == CategoryStatus.INACTIVE) {
            Span({ classes("ds-badge") }) { Text(AdminText.status(category.status)) }
        }
        Div({ classes("tree-actions") }) {
            if (CategoryRules.canAddChild(category)) {
                Button(
                    AdminText.childDepth(category.depth),
                    ButtonVariant.Ghost,
                    icon = "plus",
                    ariaLabel = AdminText.addChildTo(category.name, category.depth),
                ) { actions.onChild(category) }
            }
            if (CategoryRules.canRename(category)) {
                val label = AdminText.actionOn(category.name, AdminText.CATEGORY_RENAME)
                IconButton("pencil", label, tooltip = AdminText.CATEGORY_RENAME, id = renameButtonId(category.categoryId)) { actions.onRename(category) }
            }
            if (CategoryRules.canDeactivate(category)) {
                val label = AdminText.actionOn(category.name, AdminText.CATEGORY_DEACTIVATE)
                IconButton("ban", label, tooltip = AdminText.CATEGORY_DEACTIVATE) { actions.onDeactivate(category) }
            }
        }
    }
}
