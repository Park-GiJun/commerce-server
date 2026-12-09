package com.gijun.commerce.client.web.feature.admin.category

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.rule.CategoryRules
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.feature.admin.PanelHint
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.FormError
import com.gijun.commerce.client.web.ui.FormField
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.attempt
import com.gijun.commerce.client.web.ui.focusById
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

private const val PARENT_ID = "category-parent"
const val NAME_ID = "category-name"

@Composable
fun CategoryCreateForm(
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
