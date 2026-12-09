package com.gijun.commerce.client.web.feature.checkout

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.rule.AddressField
import com.gijun.commerce.client.core.rule.AddressProblem
import com.gijun.commerce.client.core.text.CheckoutText
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Label
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private const val FIELD_ID_PREFIX = "checkout-"
private const val ERROR_ID_SUFFIX = "-error"
private const val HINT_ID_SUFFIX = "-hint"

val AddressField.inputId: String
    get() =
        FIELD_ID_PREFIX +
            when (this) {
                AddressField.RECIPIENT_NAME -> "name"
                AddressField.RECIPIENT_PHONE -> "phone"
                AddressField.ADDRESS -> "address"
            }

private val AddressField.autocomplete: String
    get() =
        when (this) {
            AddressField.RECIPIENT_NAME -> "name"
            AddressField.RECIPIENT_PHONE -> "tel"
            AddressField.ADDRESS -> "street-address"
        }

@Composable
fun AddressInput(
    field: AddressField,
    value: String,
    type: InputType<String>,
    problem: AddressProblem?,
    onValue: (String) -> Unit,
) {
    val errorId = field.inputId + ERROR_ID_SUFFIX
    val hintId = field.inputId + HINT_ID_SUFFIX
    val invalid = problem != null
    Div({ classes("ds-field") }) {
        Label(forId = field.inputId, attrs = { classes("ds-field-label") }) { Text(CheckoutText.label(field)) }
        Input(type) {
            id(field.inputId)
            classes("ds-input")
            attr("autocomplete", field.autocomplete)
            attr("aria-required", "true")
            attr("maxlength", CheckoutText.maxLength(field).toString())
            value(value)
            onInput { onValue(it.value) }
            if (invalid) attr("aria-invalid", "true")
            attr("aria-describedby", if (invalid) "$errorId $hintId" else hintId)
        }
        if (problem != null) {
            Span({
                id(errorId)
                classes("ds-field-error")
            }) { Text(CheckoutText.problem(field, problem)) }
        }
        Span({
            id(hintId)
            classes("ds-field-hint")
        }) { Text(CheckoutText.rule(field)) }
    }
}
