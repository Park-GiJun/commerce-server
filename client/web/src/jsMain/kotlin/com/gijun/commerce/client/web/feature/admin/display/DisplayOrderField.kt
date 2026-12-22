package com.gijun.commerce.client.web.feature.admin.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.web.ui.FormField
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Text

@Composable
fun DisplayOrderField(
    inputId: String,
    value: String,
    error: String?,
    onInput: (String) -> Unit,
) {
    FormField(inputId, AdminLabelText.DISPLAY_ORDER_OPTIONAL, error = error, hint = DisplayText.ORDER_HINT) { describedBy ->
        Input(InputType.Text) {
            id(inputId)
            classes("ds-input")
            attr("inputmode", "numeric")
            attr("autocomplete", "off")
            if (error != null) attr("aria-invalid", "true")
            if (describedBy != null) attr("aria-describedby", describedBy)
            value(value)
            onInput { event -> onInput(event.value.filter { it in '0'..'9' }.take(DISPLAY_ORDER_DIGITS + 1)) }
        }
    }
}
