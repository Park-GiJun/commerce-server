package com.gijun.commerce.client.web.feature.checkout

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.rule.AddressField
import com.gijun.commerce.client.core.rule.AddressProblem
import com.gijun.commerce.client.core.text.CheckoutText
import com.gijun.commerce.client.web.ui.FormField
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.dom.Input

private const val FIELD_ID_PREFIX = "checkout-"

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
    FormField(
        inputId = field.inputId,
        label = CheckoutText.label(field),
        error = problem?.let { CheckoutText.problem(field, it) },
        hint = CheckoutText.rule(field),
    ) { describedBy ->
        Input(type) {
            id(field.inputId)
            classes("ds-input")
            attr("autocomplete", field.autocomplete)
            attr("aria-required", "true")
            attr("maxlength", CheckoutText.maxLength(field).toString())
            value(value)
            onInput { onValue(it.value) }
            if (problem != null) attr("aria-invalid", "true")
            if (describedBy != null) attr("aria-describedby", describedBy)
        }
    }
}
