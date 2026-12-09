package com.gijun.commerce.client.web.feature.admin.category

import com.gijun.commerce.client.contract.CategoryStatus
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.rule.CategoryRules
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.web.ui.GridColumn
import com.gijun.commerce.client.web.ui.actionButtonHtml
import com.gijun.commerce.client.web.ui.badgeHtml
import com.gijun.commerce.client.web.ui.dsObject
import com.gijun.commerce.client.web.ui.escapeHtml

const val ACTION_CHILD = "child"
const val ACTION_RENAME = "rename"
const val ACTION_DEACTIVATE = "deactivate"
private const val WIDTH_ID = 88
private const val WIDTH_DEPTH = 80
private const val WIDTH_STATUS = 80
private const val WIDTH_ACTIONS = 250

private val CategoryStatus.badge: String
    get() =
        when (this) {
            CategoryStatus.ACTIVE -> "ds-badge-success"
            CategoryStatus.INACTIVE -> "ds-badge-danger"
        }

fun categoryRows(
    tree: List<Category>,
    flat: List<Category>,
): List<Any> =
    flat.map { category ->
        dsObject(
            "categoryId" to category.categoryId,
            "name" to category.name,
            "depth" to category.depth,
            "depthLabel" to AdminText.depth(category.depth),
            "parent" to (category.parentId?.let { CategoryTree.pathName(tree, it) } ?: AdminText.NO_VALUE),
            "status" to category.status.name,
            "actions" to
                listOfNotNull(
                    actionButtonHtml(ACTION_CHILD, category.categoryId, "${AdminText.childDepth(category.depth)} 만들기")
                        .takeIf { CategoryRules.canAddChild(category) },
                    actionButtonHtml(ACTION_RENAME, category.categoryId, "이름 변경").takeIf { CategoryRules.canRename(category) },
                    actionButtonHtml(ACTION_DEACTIVATE, category.categoryId, "비활성화", danger = true)
                        .takeIf { CategoryRules.canDeactivate(category) },
                ).joinToString(""),
        )
    }

fun categoryColumns(): List<GridColumn> =
    listOf(
        GridColumn("categoryId", "분류 ID", width = WIDTH_ID, sortable = false),
        GridColumn("name", "이름", sortable = false, render = { value, row ->
            "<span class=\"tree-name\" data-depth=\"${row.depth}\">${escapeHtml(value.toString())}</span>"
        }),
        GridColumn("depthLabel", "단계", width = WIDTH_DEPTH, sortable = false),
        GridColumn("parent", "상위 분류", sortable = false),
        GridColumn("status", "상태", width = WIDTH_STATUS, sortable = false, render = { value, _ ->
            val status = CategoryStatus.of(value.toString()) ?: CategoryStatus.ACTIVE
            badgeHtml(AdminText.status(status), status.badge)
        }),
        GridColumn("actions", "할 일", width = WIDTH_ACTIONS, render = { value, _ -> value.toString() }, sortable = false),
    )
