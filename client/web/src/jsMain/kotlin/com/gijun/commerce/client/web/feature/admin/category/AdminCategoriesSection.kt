package com.gijun.commerce.client.web.feature.admin.category

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.ShellText
import com.gijun.commerce.client.core.text.UiText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.CategoryMenu
import com.gijun.commerce.client.web.feature.admin.AdminLayout
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.attempt
import com.gijun.commerce.client.web.ui.confirm
import com.gijun.commerce.client.web.ui.focusSoon
import com.gijun.commerce.client.web.ui.toast

@Composable
fun AdminCategoriesSection() {
    var tree by remember { mutableStateOf<Load<List<Category>>>(Load.Loading) }
    var parentId by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<Category?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun reload() {
        val loaded = Load.of { Backend.api.adminCategories() }
        if (loaded is Load.Ready || tree !is Load.Ready) tree = loaded
        CategoryMenu.refresh()
    }
    LaunchedEffect(Unit) { reload() }

    LoadView(tree, ShellText.CATEGORIES_LOADING, onRetry = {
        tree = Load.Loading
        scope.attempt { reload() }
    }) { loaded ->
        val flat = remember(loaded) { CategoryTree.flatten(loaded) }
        val target = renaming?.let { old -> flat.firstOrNull { it.categoryId == old.categoryId } }
        AdminLayout(
            panelTitle = if (target != null) AdminLabelText.CATEGORY_RENAME_TITLE else AdminLabelText.CATEGORY_CREATE_TITLE,
            panelHint = AdminText.CATEGORY_PICK_HINT.takeIf { target == null },
            panel = {
                if (target != null) {
                    CategoryRenameForm(target, onDone = {
                        renaming = null
                        scope.attempt {
                            reload()
                            scope.focusSoon(renameButtonId(target.categoryId))
                        }
                    })
                } else {
                    CategoryCreateForm(flat, parentId, { parentId = it }) { scope.attempt { reload() } }
                }
            },
        ) {
            CategoryTreeList(
                loaded,
                pickedId = target?.categoryId ?: parentId.takeIf { it.isNotEmpty() },
                actions =
                    CategoryActions(
                        onChild = { category ->
                            renaming = null
                            parentId = category.categoryId
                            scope.focusSoon(NAME_ID)
                        },
                        onRename = { category ->
                            renaming = category
                            scope.focusSoon(RENAME_ID)
                        },
                        onDeactivate = { category ->
                            scope.attempt {
                                val agreed =
                                    confirm(
                                        title = AdminText.CATEGORY_DEACTIVATE_TITLE,
                                        message = AdminText.categoryDeactivateConfirm(category.name),
                                        confirmText = AdminText.CATEGORY_DEACTIVATE,
                                        cancelText = UiText.BACK,
                                        tone = Tone.Danger,
                                    )
                                if (agreed) {
                                    val changed = Backend.api.deactivateCategory(category.categoryId)
                                    if (renaming?.categoryId == category.categoryId) renaming = null
                                    if (parentId == category.categoryId) parentId = ""
                                    reload()
                                    toast(AdminText.deactivated(changed.name), Tone.Success)
                                }
                            }
                        },
                    ),
            )
        }
    }
}
