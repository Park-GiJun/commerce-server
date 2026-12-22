package com.gijun.commerce.client.web.feature.admin.category

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.model.Category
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
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Text

const val RENAME_ID = "category-rename"

@Composable
fun CategoryRenameForm(
    target: Category,
    onDone: () -> Unit,
) {
    var name by remember(target.categoryId) { mutableStateOf(target.name) }
    val submit = rememberSubmitState(target.categoryId)
    val nameError = AdminText.categoryNameRule.takeIf { submit.submitted && CategoryRules.name(name) == null }

    Form(attrs = {
        classes("admin-form")
        attr("novalidate", "")
        onSubmit { event ->
            event.preventDefault()
            submit.submit(RENAME_ID.takeIf { CategoryRules.name(name) == null }) {
                val renamed = Backend.api.renameCategory(target.categoryId, name)
                toast(AdminText.renamed(renamed.name), Tone.Success)
                onDone()
            }
        }
    }) {
        FormField(RENAME_ID, AdminLabelText.newNameOf(target.categoryId, AdminText.depth(target.depth)), error = nameError) { describedBy ->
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
        FormError(submit.failure)
        Button(AdminLabelText.RENAME_SUBMIT, ButtonVariant.Primary, icon = "pencil", block = true, busy = submit.busy, submit = true)
        Button(AdminText.STOP, ButtonVariant.Secondary, block = true) { onDone() }
    }
}
