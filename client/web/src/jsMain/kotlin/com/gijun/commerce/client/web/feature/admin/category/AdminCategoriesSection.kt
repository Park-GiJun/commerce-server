package com.gijun.commerce.client.web.feature.admin.category

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.CategoryStatus
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.rule.CategoryRules
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.CategoryMenu
import com.gijun.commerce.client.web.ui.AdminLayout
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.DsGrid
import com.gijun.commerce.client.web.ui.FormError
import com.gijun.commerce.client.web.ui.FormField
import com.gijun.commerce.client.web.ui.GridColumn
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PanelHint
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.actionButtonHtml
import com.gijun.commerce.client.web.ui.attempt
import com.gijun.commerce.client.web.ui.badgeHtml
import com.gijun.commerce.client.web.ui.confirm
import com.gijun.commerce.client.web.ui.dsObject
import com.gijun.commerce.client.web.ui.escapeHtml
import com.gijun.commerce.client.web.ui.focusById
import com.gijun.commerce.client.web.ui.focusSoon
import com.gijun.commerce.client.web.ui.toast
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.attributes.selected
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Option
import org.jetbrains.compose.web.dom.Select
import org.jetbrains.compose.web.dom.Text

private const val ACTION_CHILD = "child"
private const val ACTION_RENAME = "rename"
private const val ACTION_DEACTIVATE = "deactivate"
private const val PARENT_ID = "category-parent"
private const val NAME_ID = "category-name"
private const val RENAME_ID = "category-rename"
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

    LoadView(tree, "분류를 불러오는 중") { loaded ->
        val flat = remember(loaded) { CategoryTree.flatten(loaded) }
        val rows =
            remember(loaded) {
                flat.map { category ->
                    dsObject(
                        "categoryId" to category.categoryId,
                        "name" to category.name,
                        "depth" to category.depth,
                        "depthLabel" to AdminText.depth(category.depth),
                        "parent" to (category.parentId?.let { CategoryTree.pathName(loaded, it) } ?: AdminText.NO_VALUE),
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
            }
        val columns =
            remember {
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
            }
        val target = renaming?.let { old -> flat.firstOrNull { it.categoryId == old.categoryId } }
        AdminLayout(
            panelTitle = if (target != null) "분류 이름 변경" else "분류 만들기",
            panel = {
                if (target != null) {
                    RenameForm(target, onDone = {
                        renaming = null
                        scope.attempt { reload() }
                    })
                } else {
                    CreateForm(flat, parentId, { parentId = it }) { scope.attempt { reload() } }
                }
            },
        ) {
            DsGrid(columns, rows, "categoryId", "분류가 없습니다", label = "분류 목록") { action, categoryId ->
                val category = flat.firstOrNull { it.categoryId == categoryId } ?: return@DsGrid
                when (action) {
                    ACTION_CHILD -> {
                        renaming = null
                        parentId = categoryId
                        scope.focusSoon(NAME_ID)
                    }
                    ACTION_RENAME -> {
                        renaming = category
                        scope.focusSoon(RENAME_ID)
                    }
                    ACTION_DEACTIVATE ->
                        scope.attempt {
                            val agreed =
                                confirm(
                                    title = "분류 비활성화",
                                    message = "\"${category.name}\"을(를) 비활성화할까요? ${AdminText.CATEGORY_DEACTIVATE_WARNING}",
                                    confirmText = "비활성화",
                                    cancelText = "돌아가기",
                                    tone = Tone.Danger,
                                )
                            if (agreed) {
                                val changed = Backend.api.deactivateCategory(categoryId)
                                if (renaming?.categoryId == categoryId) renaming = null
                                if (parentId == categoryId) parentId = ""
                                reload()
                                toast(AdminText.deactivated(changed.name), Tone.Success)
                            }
                        }
                }
            }
        }
    }
}

@Composable
private fun CreateForm(
    flat: List<Category>,
    parentId: String,
    onParent: (String) -> Unit,
    onCreated: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val parents = flat.filter { CategoryRules.canAddChild(it) }
    val parent = parents.firstOrNull { it.categoryId == parentId }
    val nameError = AdminText.categoryNameRule.takeIf { submitted && CategoryRules.name(name) == null }

    Form(attrs = {
        classes("admin-form")
        attr("novalidate", "")
        onSubmit { event ->
            event.preventDefault()
            submitted = true
            if (CategoryRules.name(name) == null) {
                focusById(NAME_ID)
                return@onSubmit
            }
            if (busy) return@onSubmit
            busy = true
            failure = null
            scope.attempt(onFailure = {
                failure = it
                busy = false
            }) {
                val created = Backend.api.createCategory(name, parent?.categoryId)
                name = ""
                submitted = false
                busy = false
                toast(AdminText.created(created.name), Tone.Success)
                onCreated()
            }
        }
    }) {
        FormField(PARENT_ID, "상위 분류", hint = "${AdminText.childDepth(parent?.depth)}을(를) 만듭니다") { describedBy ->
            Div({ classes("ds-select-native") }) {
                Select({
                    id(PARENT_ID)
                    if (describedBy != null) attr("aria-describedby", describedBy)
                    onChange { onParent(it.value.orEmpty()) }
                }) {
                    Option("", { if (parent == null) selected() }) { Text(AdminText.NO_PARENT) }
                    parents.forEach { candidate ->
                        Option(candidate.categoryId, { if (candidate.categoryId == parent?.categoryId) selected() }) {
                            Text(CategoryTree.pathName(flat.filter { it.depth == 1 }, candidate.categoryId))
                        }
                    }
                }
            }
        }
        FormField(NAME_ID, "분류 이름", error = nameError) { describedBy ->
            Input(InputType.Text) {
                id(NAME_ID)
                classes("ds-input")
                attr("maxlength", CommerceRules.CATEGORY_NAME_MAX_LENGTH.toString())
                attr("autocomplete", "off")
                attr("aria-required", "true")
                if (nameError != null) attr("aria-invalid", "true")
                if (describedBy != null) attr("aria-describedby", describedBy)
                value(name)
                onInput { name = it.value }
            }
        }
        FormError(failure)
        Button("${AdminText.childDepth(parent?.depth)} 만들기", ButtonVariant.Primary, icon = "plus", block = true, enabled = !busy, submit = true)
        PanelHint("표의 \"중분류 만들기\" · \"소분류 만들기\"를 누르면 그 분류가 상위 분류로 잡힙니다.")
    }
}

@Composable
private fun RenameForm(
    target: Category,
    onDone: () -> Unit,
) {
    var name by remember(target.categoryId) { mutableStateOf(target.name) }
    var submitted by remember(target.categoryId) { mutableStateOf(false) }
    var busy by remember(target.categoryId) { mutableStateOf(false) }
    var failure by remember(target.categoryId) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val nameError = AdminText.categoryNameRule.takeIf { submitted && CategoryRules.name(name) == null }

    Form(attrs = {
        classes("admin-form")
        attr("novalidate", "")
        onSubmit { event ->
            event.preventDefault()
            submitted = true
            if (CategoryRules.name(name) == null) {
                focusById(RENAME_ID)
                return@onSubmit
            }
            if (busy) return@onSubmit
            busy = true
            failure = null
            scope.attempt(onFailure = {
                failure = it
                busy = false
            }) {
                val renamed = Backend.api.renameCategory(target.categoryId, name)
                busy = false
                toast(AdminText.renamed(renamed.name), Tone.Success)
                onDone()
            }
        }
    }) {
        FormField(RENAME_ID, "${target.categoryId} · ${AdminText.depth(target.depth)}의 새 이름", error = nameError) { describedBy ->
            Input(InputType.Text) {
                id(RENAME_ID)
                classes("ds-input")
                attr("maxlength", CommerceRules.CATEGORY_NAME_MAX_LENGTH.toString())
                attr("autocomplete", "off")
                attr("aria-required", "true")
                if (nameError != null) attr("aria-invalid", "true")
                if (describedBy != null) attr("aria-describedby", describedBy)
                value(name)
                onInput { name = it.value }
            }
        }
        FormError(failure)
        Button("이름 바꾸기", ButtonVariant.Primary, icon = "pencil", block = true, enabled = !busy, submit = true)
        Button("그만두기", ButtonVariant.Secondary, block = true) { onDone() }
    }
}
