package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.web.app.Router
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.disabled
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.A
import org.jetbrains.compose.web.dom.Button as HtmlButton
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun <T> rememberLoad(
    vararg keys: Any?,
    block: suspend () -> T,
): Load<T> {
    var state by remember(*keys) { mutableStateOf<Load<T>>(Load.Loading) }
    LaunchedEffect(*keys) {
        state = Load.of(block)
    }
    return state
}

@Composable
fun <T> LoadView(
    load: Load<T>,
    loadingLabel: String,
    content: @Composable (T) -> Unit,
) {
    when (load) {
        is Load.Loading -> Div({ classes("state") }) { Spinner(loadingLabel) }
        is Load.Failed -> StateBlock("circle-alert", "불러오지 못했습니다", load.message, danger = true)
        is Load.Ready -> content(load.value)
    }
}

@Composable
fun PageHeader(
    title: String,
    sub: String? = null,
    actions: @Composable () -> Unit = {},
) {
    Div({ classes("page-header") }) {
        Div({ classes("page-header-text") }) {
            H1({ classes("page-title") }) { Text(title) }
            if (sub != null) P({ classes("page-sub") }) { Text(sub) }
        }
        Div({ classes("page-actions") }) { actions() }
    }
}

@Composable
fun Card(
    title: String? = null,
    vararg classNames: String,
    content: @Composable () -> Unit,
) {
    Section({ classes("card", *classNames) }) {
        if (title != null) {
            Div({ classes("card-head") }) {
                H2({ classes("card-title") }) { Text(title) }
            }
        }
        content()
    }
}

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
    onClick: () -> Unit = {},
) {
    HtmlButton({
        classes(*variant.classNames.toTypedArray())
        if (small) classes("ds-button-sm")
        if (block) classes("ds-button-block")
        if (extraClass != null) classes(extraClass)
        type(if (submit) ButtonType.Submit else ButtonType.Button)
        if (!enabled) disabled()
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
    onClick: () -> Unit,
) {
    HtmlButton({
        classes("ds-button", "ds-button-ghost", "ds-button-icon")
        if (extraClass != null) classes(extraClass)
        type(ButtonType.Button)
        attr("aria-label", label)
        if (expanded != null) attr("aria-expanded", expanded.toString())
        if (controls != null) attr("aria-controls", controls)
        onClick { onClick() }
    }) { Icon(icon) }
}

@Composable
fun AppLink(
    url: String,
    vararg classNames: String,
    current: Boolean = false,
    id: String? = null,
    content: @Composable () -> Unit,
) {
    A(href = url, attrs = {
        classes(*classNames)
        if (id != null) id(id)
        if (current) attr("aria-current", "page")
        onClick { event ->
            if (event.ctrlKey || event.metaKey || event.shiftKey || event.button.toInt() != 0) return@onClick
            event.preventDefault()
            Router.go(url)
        }
    }) { content() }
}

@Composable
fun Spinner(label: String) {
    Span({
        classes("spinner")
        attr("role", "status")
    }) {
        Icon("loader-circle", "spinner-icon")
        Span { Text(label) }
    }
}

@Composable
fun StateBlock(
    icon: String,
    title: String,
    body: String,
    danger: Boolean = false,
    action: @Composable () -> Unit = {},
) {
    Div({
        classes("state")
        if (danger) classes("is-danger")
        attr("role", if (danger) "alert" else "status")
    }) {
        Icon(icon, "ds-icon-xl", "state-icon")
        P({ classes("state-title") }) { Text(title) }
        P({ classes("state-body") }) { Text(body) }
        action()
    }
}
