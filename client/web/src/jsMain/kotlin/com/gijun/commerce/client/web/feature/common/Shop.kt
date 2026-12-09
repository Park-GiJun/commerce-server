package com.gijun.commerce.client.web.feature.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.CartRules
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Icon
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button as HtmlButton
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Img
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.Ol
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private const val HOME = "홈"
private const val WON = "원"
private const val QUANTITY_DIGITS = 2

@Composable
fun Breadcrumb(
    path: List<Category>,
    last: String? = null,
) {
    val tail = path.size - 1
    Nav({
        classes("breadcrumb")
        attr("aria-label", "지금 위치")
    }) {
        Ol {
            Li { AppLink(Route.MAIN_URL) { Text(HOME) } }
            path.forEachIndexed { index, category ->
                Li {
                    if (index == tail && last == null) {
                        Span({ attr("aria-current", "page") }) { Text(category.name) }
                    } else {
                        AppLink(Route.categoryUrl(category.categoryId)) { Text(category.name) }
                    }
                }
            }
            if (last != null) Li { Span({ attr("aria-current", "page") }) { Text(last) } }
        }
    }
}

@Composable
fun Thumb(
    imageUrl: String?,
    vararg classNames: String,
) {
    var failed by remember(imageUrl) { mutableStateOf(false) }
    Div({ classes("thumb", *classNames) }) {
        if (imageUrl == null || failed) {
            Icon("image", "thumb-empty")
        } else {
            Img(src = Backend.imageSrc(imageUrl), alt = "") {
                attr("loading", "lazy")
                attr("decoding", "async")
                addEventListener("error") { failed = true }
            }
        }
    }
}

@Composable
fun Price(
    amount: Long,
    vararg classNames: String,
) {
    Span({ classes("price", *classNames) }) {
        Text(Format.number(amount))
        Span({ classes("price-unit") }) { Text(WON) }
    }
}

@Composable
fun AmountRow(
    label: String,
    value: String,
    total: Boolean = false,
) {
    Div({
        classes("amount-row")
        if (total) classes("is-total")
    }) {
        Span({ classes("amount-label") }) { Text(label) }
        Span({ classes("amount-value") }) { Text(value) }
    }
}

@Composable
fun QuantityStepper(
    value: Long,
    label: String,
    live: Boolean = false,
    onCommit: (Long) -> Unit,
) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    val invalid = text.toLongOrNull()?.let { CartRules.isQuantity(it) } != true
    val atMin = value <= CommerceRules.CART_QUANTITY_MIN
    val atMax = value >= CommerceRules.CART_QUANTITY_MAX
    Div({ classes("stepper-wrap") }) {
        Div({
            classes("stepper")
            attr("role", "group")
            attr("aria-label", label)
        }) {
            StepButton("minus", "수량 줄이기", atMin) { onCommit(value - 1) }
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
            StepButton("plus", "수량 늘리기", atMax) { onCommit(value + 1) }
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
