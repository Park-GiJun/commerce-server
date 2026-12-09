package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Label
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private const val ERROR_SUFFIX = "-error"
private const val HINT_SUFFIX = "-hint"

@Composable
fun FormField(
    inputId: String,
    label: String,
    error: String? = null,
    hint: String? = null,
    control: @Composable (describedBy: String?) -> Unit,
) {
    val errorId = inputId + ERROR_SUFFIX
    val hintId = inputId + HINT_SUFFIX
    val describedBy = listOfNotNull(errorId.takeIf { error != null }, hintId.takeIf { hint != null }).joinToString(" ").ifEmpty { null }
    Div({ classes("ds-field") }) {
        Label(forId = inputId, attrs = { classes("ds-field-label") }) { Text(label) }
        control(describedBy)
        if (error != null) {
            Span({
                id(errorId)
                classes("ds-field-error")
            }) { Text(error) }
        }
        if (hint != null) {
            Span({
                id(hintId)
                classes("ds-field-hint")
            }) { Text(hint) }
        }
    }
}

@Composable
fun FormError(message: String?) {
    P({
        classes("ds-field-error", "form-error")
        attr("role", "alert")
    }) { Text(message.orEmpty()) }
}
