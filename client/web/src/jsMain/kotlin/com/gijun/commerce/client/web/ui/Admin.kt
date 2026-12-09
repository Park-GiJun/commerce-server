package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.web.feature.admin.promotion.badge
import com.gijun.commerce.client.web.feature.order.badgeClass
import com.gijun.commerce.client.web.main
import com.gijun.commerce.client.web.platform.awaitNextFrame
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.browser.document
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.dom.Aside
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Label
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.w3c.dom.HTMLElement

private const val ERROR_SUFFIX = "-error"
private const val HINT_SUFFIX = "-hint"

class ChipLink(
    val label: String,
    val url: String,
    val current: Boolean,
)

@Composable
fun FilterChips(
    label: String,
    chips: List<ChipLink>,
) {
    Nav({
        classes("filter-chips")
        attr("aria-label", label)
    }) {
        chips.forEach { chip -> AppLink(chip.url, "chip", current = chip.current) { Text(chip.label) } }
    }
}

@Composable
fun AdminLayout(
    panelTitle: String,
    panel: @Composable () -> Unit,
    main: @Composable () -> Unit,
) {
    Div({ classes("admin-layout") }) {
        Div({ classes("admin-main") }) { main() }
        Aside({
            classes("card", "admin-panel")
            attr("aria-label", panelTitle)
        }) {
            H2({ classes("card-title") }) { Text(panelTitle) }
            panel()
        }
    }
}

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

@Composable
fun PanelHint(text: String) {
    P({ classes("cart-hint") }) { Text(text) }
}

fun focusById(id: String) {
    document.getElementById(id).unsafeCast<HTMLElement?>()?.focus()
}

fun CoroutineScope.focusSoon(id: String) {
    launch {
        awaitNextFrame()
        focusById(id)
    }
}

fun CoroutineScope.attempt(
    onFailure: (String) -> Unit = { toast(it, Tone.Danger) },
    block: suspend () -> Unit,
) {
    launch {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onFailure(ErrorText.of(e))
        }
    }
}

fun actionButtonHtml(
    action: String,
    id: String,
    label: String,
    danger: Boolean = false,
): String {
    val variant = if (danger) "ds-button-danger-soft" else "ds-button-secondary"
    return "<button type=\"button\" class=\"ds-button $variant ds-button-sm grid-action\" " +
        "data-action=\"${escapeHtml(action)}\" data-id=\"${escapeHtml(id)}\">${escapeHtml(label)}</button>"
}

fun badgeHtml(
    label: String,
    badgeClass: String,
): String = "<span class=\"ds-badge ${escapeHtml(badgeClass)}\">${escapeHtml(label)}</span>"
