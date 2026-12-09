package com.gijun.commerce.client.web.ui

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
): String {
    val variant = if (danger) "ds-button-danger-soft" else "ds-button-secondary"
    return "<button type=\"button\" class=\"ds-button $variant ds-button-sm grid-action\" " +
        "data-action=\"${escapeHtml(action)}\" data-id=\"${escapeHtml(id)}\">${escapeHtml(label)}</button>"
}

fun badgeHtml(
    label: String,
    badgeClass: String,
): String = "<span class=\"ds-badge ${escapeHtml(badgeClass)}\">${escapeHtml(label)}</span>"
