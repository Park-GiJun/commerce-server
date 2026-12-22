package com.gijun.commerce.client.web.feature.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.rule.CartRules
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.web.ui.Icon
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button as HtmlButton
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private const val QUANTITY_DIGITS = 2

@Composable
fun QuantityStepper(
    value: Long,
    label: String,
    live: Boolean = false,
    onInvalid: (Boolean) -> Unit = {},
    onCommit: (Long) -> Unit,
) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    val invalid = text.toLongOrNull()?.let { CartRules.isQuantity(it) } != true
    LaunchedEffect(invalid) { onInvalid(invalid) }
    val atMin = value <= CommerceRules.CART_QUANTITY_MIN
    val atMax = value >= CommerceRules.CART_QUANTITY_MAX
    Div({ classes("stepper-wrap") }) {
        Div({
            classes("stepper")
            attr("role", "group")
            attr("aria-label", label)
        }) {
            StepButton("minus", SalesText.QUANTITY_DECREASE, atMin) { onCommit(value - 1) }
            Input(InputType.Text) {
                classes("ds-input", "stepper-input")
                attr("inputmode", "numeric")
                attr("autocomplete", "off")
                attr("aria-label", label)
                if (invalid) attr("aria-invalid", "true")
                value(text)
                onInput { event ->
                    val typed = event.value.filter { it in '0'..'9' }.take(QUANTITY_DIGITS)
                    text = typed
                    val quantity = typed.toLongOrNull()
                    if (live && quantity != null && CartRules.isQuantity(quantity) && quantity != value) onCommit(quantity)
                }
                onChange {
                    val quantity = text.toLongOrNull()
                    if (quantity == null || !CartRules.isQuantity(quantity)) {
                        text = value.toString()
                    } else if (quantity != value) {
                        onCommit(quantity)
                    }
                }
            }
            StepButton("plus", SalesText.QUANTITY_INCREASE, atMax) { onCommit(value + 1) }
        }
        if (invalid) {
            Span({
                classes("ds-field-error")
                attr("role", "alert")
            }) { Text(SalesText.quantityRange) }
        }
    }
}

@Composable
private fun StepButton(
    icon: String,
    label: String,
    atLimit: Boolean,
    onStep: () -> Unit,
) {
    HtmlButton({
        classes("ds-button", "ds-button-secondary", "ds-button-icon")
        type(ButtonType.Button)
        attr("aria-label", label)
        if (atLimit) attr("aria-disabled", "true")
        onClick { if (!atLimit) onStep() }
    }) { Icon(icon) }
}
