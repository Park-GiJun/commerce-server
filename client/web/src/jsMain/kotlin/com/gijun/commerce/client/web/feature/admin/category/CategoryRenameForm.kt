package com.gijun.commerce.client.web.feature.admin.category

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.rule.CategoryRules
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.web.app.Backend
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
        Button(AdminText.STOP, ButtonVariant.Secondary, block = true) { onDone() }
    }
}
