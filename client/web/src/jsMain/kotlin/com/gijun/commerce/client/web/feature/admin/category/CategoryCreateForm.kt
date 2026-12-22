package com.gijun.commerce.client.web.feature.admin.category

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.rule.CategoryRules
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.FormError
import com.gijun.commerce.client.web.ui.FormField
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.rememberSubmitState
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
    val submit = rememberSubmitState()
    val parents = flat.filter { CategoryRules.canAddChild(it) }
    val parent = parents.firstOrNull { it.categoryId == parentId }
    val nameError = AdminText.categoryNameRule.takeIf { submit.submitted && CategoryRules.name(name) == null }

    Form(attrs = {
        classes("admin-form")
        attr("novalidate", "")
        onSubmit { event ->
            event.preventDefault()
            submit.submit(NAME_ID.takeIf { CategoryRules.name(name) == null }) {
                val created = Backend.api.createCategory(name, parent?.categoryId)
                name = ""
                submit.reset()
                toast(AdminText.created(created.name), Tone.Success)
                onCreated()
            }
        }
    }) {
        FormField(PARENT_ID, AdminLabelText.PARENT_CATEGORY, hint = AdminLabelText.createsDepth(AdminText.childDepth(parent?.depth))) { describedBy ->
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
        FormField(NAME_ID, AdminLabelText.CATEGORY_NAME, error = nameError) { describedBy ->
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
        FormError(submit.failure)
        Button(AdminLabelText.createDepth(AdminText.childDepth(parent?.depth)), ButtonVariant.Primary, icon = "plus", block = true, busy = submit.busy, submit = true)
    }
}
