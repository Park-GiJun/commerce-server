package com.gijun.commerce.client.web.feature.admin.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.web.ui.FormField
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.dom.Input

@Composable
fun DisplayTimeField(
    inputId: String,
    label: String,
    value: String,
    error: String?,
    onInput: (String) -> Unit,
) {
    FormField(inputId, label, error = error) { describedBy ->
        Input(InputType.DateTimeLocal) {
            id(inputId)
            classes("ds-input")
            attr("aria-required", "true")
            if (error != null) attr("aria-invalid", "true")
            if (describedBy != null) attr("aria-describedby", describedBy)
            value(value)
            onInput { onInput(it.value) }
        }
    }
}
