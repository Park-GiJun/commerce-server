package com.gijun.commerce.client.web.feature.admin.exhibition

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.DisplayRules
import com.gijun.commerce.client.core.model.AdminExhibition
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.rule.DisplayField
import com.gijun.commerce.client.core.rule.ExhibitionForm
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.feature.admin.PanelHint
import com.gijun.commerce.client.web.feature.admin.display.DisplayOrderField
import com.gijun.commerce.client.web.feature.admin.display.DisplayTextField
import com.gijun.commerce.client.web.feature.admin.display.DisplayTimeField
import com.gijun.commerce.client.web.platform.parseLocalInput
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.FormError
import com.gijun.commerce.client.web.ui.FormField
import com.gijun.commerce.client.web.ui.IconButton
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.rememberSubmitState
import com.gijun.commerce.client.web.ui.toast
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.attributes.selected
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Ol
import org.jetbrains.compose.web.dom.Option
import org.jetbrains.compose.web.dom.Select
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.TextArea

private const val FIELD_PREFIX = "exhibition-"
private const val PICKER_ID = "exhibition-products"

private val DisplayField.exhibitionInputId: String get() = if (this == DisplayField.PRODUCTS) PICKER_ID else FIELD_PREFIX + name.lowercase()

@Composable
fun ExhibitionCreateForm(
    products: List<Product>,
    onCreated: (AdminExhibition) -> Unit,
) {
    var form by remember { mutableStateOf(ExhibitionForm()) }
    var startText by remember { mutableStateOf("") }
    var endText by remember { mutableStateOf("") }
    val submit = rememberSubmitState()
    val problems = form.problems
    val byId = remember(products) { products.associateBy { it.productId } }

    fun error(field: DisplayField): String? = DisplayText.problem(field).takeIf { submit.submitted && field in problems }

    Form(attrs = {
        classes("admin-form")
        attr("novalidate", "")
        onSubmit { event ->
            event.preventDefault()
            submit.submit(DisplayField.entries.firstOrNull { it in problems }?.exhibitionInputId) {
                val created = Backend.display.createExhibition(form.toRequest() ?: return@submit)
                form = ExhibitionForm()
                startText = ""
                endText = ""
                submit.reset()
                toast(DisplayText.created(created.title), Tone.Success)
                onCreated(created)
            }
        }
    }) {
        DisplayTextField(DisplayField.TITLE.exhibitionInputId, AdminLabelText.TITLE, form.title, error(DisplayField.TITLE), DisplayRules.TITLE_MAX_LENGTH) {
            form = form.copy(title = it)
        }
        FormField(DisplayField.DESCRIPTION.exhibitionInputId, AdminLabelText.DESCRIPTION_OPTIONAL, error = error(DisplayField.DESCRIPTION)) { describedBy ->
            TextArea(form.description) {
                id(DisplayField.DESCRIPTION.exhibitionInputId)
                classes("ds-textarea")
                attr("maxlength", DisplayRules.DESCRIPTION_MAX_LENGTH.toString())
                if (error(DisplayField.DESCRIPTION) != null) attr("aria-invalid", "true")
                if (describedBy != null) attr("aria-describedby", describedBy)
                onInput { form = form.copy(description = it.value) }
            }
        }
        DisplayTimeField(DisplayField.STARTS_AT.exhibitionInputId, AdminLabelText.STARTS_AT, startText, error(DisplayField.STARTS_AT)) {
            startText = it
            form = form.copy(startsAtMillis = parseLocalInput(it))
        }
        DisplayTimeField(DisplayField.ENDS_AT.exhibitionInputId, AdminLabelText.ENDS_AT, endText, error(DisplayField.ENDS_AT)) {
            endText = it
            form = form.copy(endsAtMillis = parseLocalInput(it))
        }
        DisplayOrderField(DisplayField.DISPLAY_ORDER.exhibitionInputId, form.displayOrder, error(DisplayField.DISPLAY_ORDER)) {
            form = form.copy(displayOrder = it)
        }
        FormField(PICKER_ID, AdminLabelText.ADD_PRODUCT, error = error(DisplayField.PRODUCTS), hint = DisplayText.exhibitionProductsRule) { describedBy ->
            Div({ classes("ds-select-native") }) {
                Select({
                    id(PICKER_ID)
                    if (error(DisplayField.PRODUCTS) != null) attr("aria-invalid", "true")
                    if (describedBy != null) attr("aria-describedby", describedBy)
                    onChange { event ->
                        val picked = event.value.orEmpty()
                        if (picked.isNotEmpty()) form = form.add(picked)
                        event.target.value = ""
                    }
                }) {
                    Option("", { selected() }) { Text(DisplayText.PICK_PRODUCT) }
                    products.filter { it.productId !in form.productIds }.forEach { product ->
                        Option(product.productId) { Text(product.name) }
                    }
                }
            }
        }
        if (form.productIds.isEmpty()) {
            PanelHint(DisplayText.NO_PRODUCTS_PICKED)
        } else {
            Ol({ classes("picked-list") }) {
                form.productIds.forEachIndexed { index, productId ->
                    val name = byId[productId]?.name ?: productId
                    Li({ classes("picked-row") }) {
                        Span({ classes("picked-position") }) { Text((index + 1).toString()) }
                        Span({ classes("picked-name") }) { Text(name) }
                        IconButton("arrow-up", AdminLabelText.moveUp(name)) { form = form.move(productId, -1) }
                        IconButton("arrow-down", AdminLabelText.moveDown(name)) { form = form.move(productId, 1) }
                        IconButton("x", AdminLabelText.remove(name)) { form = form.remove(productId) }
                    }
                }
            }
        }
        FormError(submit.failure)
        Button(AdminLabelText.DRAFT_SUBMIT, ButtonVariant.Primary, icon = "plus", block = true, busy = submit.busy, submit = true)
    }
}
