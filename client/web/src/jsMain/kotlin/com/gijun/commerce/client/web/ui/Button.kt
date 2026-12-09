package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.disabled
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button as HtmlButton
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

enum class ButtonVariant(
    val classNames: List<String>,
) {
    Primary(listOf("ds-button")),
    Secondary(listOf("ds-button", "ds-button-secondary")),
    Ghost(listOf("ds-button", "ds-button-ghost")),
    DangerSoft(listOf("ds-button", "ds-button-danger-soft")),
}

@Composable
fun Button(
    label: String,
    variant: ButtonVariant = ButtonVariant.Secondary,
    icon: String? = null,
    small: Boolean = false,
    block: Boolean = false,
    enabled: Boolean = true,
    submit: Boolean = false,
    extraClass: String? = null,
    ariaLabel: String? = null,
    onClick: () -> Unit = {},
) {
    HtmlButton({
        classes(*variant.classNames.toTypedArray())
        if (small) classes("ds-button-sm")
        if (block) classes("ds-button-block")
        if (extraClass != null) classes(extraClass)
        type(if (submit) ButtonType.Submit else ButtonType.Button)
        if (!enabled) disabled()
        if (ariaLabel != null) attr("aria-label", ariaLabel)
        if (!submit) onClick { onClick() }
    }) {
        if (icon != null) Icon(icon)
        Span { Text(label) }
    }
}

@Composable
fun IconButton(
    icon: String,
    label: String,
    extraClass: String? = null,
    expanded: Boolean? = null,
    controls: String? = null,
    tooltip: String? = null,
    onClick: () -> Unit,
) {
    HtmlButton({
        classes("ds-button", "ds-button-ghost", "ds-button-icon")
        if (extraClass != null) classes(extraClass)
        type(ButtonType.Button)
        attr("aria-label", label)
        if (tooltip != null) {
            classes("ds-tooltip")
            attr("data-tooltip", tooltip)
        }
        if (expanded != null) attr("aria-expanded", expanded.toString())
        if (controls != null) attr("aria-controls", controls)
        onClick { onClick() }
    }) { Icon(icon) }
}
