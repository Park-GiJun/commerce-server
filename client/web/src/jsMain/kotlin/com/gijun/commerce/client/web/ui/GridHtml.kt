package com.gijun.commerce.client.web.ui

import com.gijun.commerce.client.web.platform.awaitNextFrame
import kotlinx.browser.document
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.w3c.dom.HTMLElement
import org.w3c.dom.asList

fun escapeHtml(value: String): String =
    value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

fun actionButtonHtml(
    action: String,
    id: String,
    label: String,
    danger: Boolean = false,
    busy: Boolean = false,
    ariaLabel: String? = null,
): String {
    val variant = if (danger) "ds-button-danger-soft" else "ds-button-secondary"
    val named = if (ariaLabel == null) "" else " aria-label=\"${escapeHtml(ariaLabel)}\""
    val off = if (busy) " disabled aria-busy=\"true\"" else ""
    return "<button type=\"button\" class=\"ds-button $variant ds-button-sm grid-action\" " +
        "data-action=\"${escapeHtml(action)}\" data-id=\"${escapeHtml(id)}\"$named$off>${escapeHtml(label)}</button>"
}

fun badgeHtml(
    label: String,
    badgeClass: String,
): String = "<span class=\"ds-badge ${escapeHtml(badgeClass)}\">${escapeHtml(label)}</span>"

fun CoroutineScope.focusGridActionSoon(
    action: String,
    id: String,
) {
    launch {
        awaitNextFrame()
        document
            .querySelectorAll("ds-grid [data-action]")
            .asList()
            .map { it.unsafeCast<HTMLElement>() }
            .firstOrNull { it.dataset.asDynamic().action == action && it.dataset.asDynamic().id == id }
            ?.focus()
    }
}
