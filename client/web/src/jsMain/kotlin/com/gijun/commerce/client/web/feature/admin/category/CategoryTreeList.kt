package com.gijun.commerce.client.web.feature.admin.category

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.ShellText
import com.gijun.commerce.client.web.ui.StateBlock
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

@Composable
fun CategoryTreeList(
    tree: List<Category>,
    pickedId: String?,
    actions: CategoryActions,
) {
    if (tree.isEmpty()) {
        StateBlock("list-tree", ShellText.CATEGORIES_EMPTY, AdminText.CATEGORY_EMPTY_BODY)
        return
    }
    Div({
        classes("tree-list")
        attr("role", "group")
        attr("aria-label", AdminText.CATEGORY_LIST)
    }) {
        tree.forEach { root ->
            Section({
                classes("card", "tree-group")
                attr("aria-label", root.name)
            }) {
                CategoryRow(root, root.categoryId == pickedId, actions)
                if (root.children.isEmpty()) {
                    P({ classes("tree-none") }) { Text(AdminText.noChildren(root.depth)) }
                } else {
                    CategoryBranch(root.children, pickedId, actions)
                }
            }
        }
    }
}

@Composable
private fun CategoryBranch(
    nodes: List<Category>,
    pickedId: String?,
    actions: CategoryActions,
) {
    Ul({ classes("tree-branch") }) {
        nodes.forEach { node ->
            Li {
                CategoryRow(node, node.categoryId == pickedId, actions)
                if (node.children.isNotEmpty()) CategoryBranch(node.children, pickedId, actions)
            }
        }
    }
}
