package com.gijun.commerce.client.web.feature.admin.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.web.ui.FormField
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Text

@Composable
fun DisplayTextField(
    inputId: String,
    label: String,
    value: String,
    error: String?,
    maxLength: Int,
    hint: String? = null,
    url: Boolean = false,
    onInput: (String) -> Unit,
) {
    FormField(inputId, label, error = error, hint = hint) { describedBy ->
        Input(InputType.Text) {
            id(inputId)
            classes("ds-input")
            attr("maxlength", maxLength.toString())
            attr("autocomplete", "off")
            if (url) attr("inputmode", "url")
            if (error != null) attr("aria-invalid", "true")
            if (describedBy != null) attr("aria-describedby", describedBy)
            value(value)
            onInput { onInput(it.value) }
        }
    }
}
