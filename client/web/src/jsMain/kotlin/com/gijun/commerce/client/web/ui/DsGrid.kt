package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.browser.document
import kotlinx.browser.window
import org.jetbrains.compose.web.dom.TagElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event

const val PINNED_RIGHT = "right"

class GridColumn(
    val key: String,
    val label: String,
    val width: Int? = null,
    val numeric: Boolean = false,
    val align: String? = null,
    val render: ((dynamic, dynamic) -> String)? = null,
    val sortable: Boolean = true,
    val pinned: String? = null,
) {
    fun toJs(gridSortable: Boolean = true): Any =
        dsObject(
            "key" to key,
            "label" to label,
            "width" to width,
            "type" to if (numeric) "number" else null,
            "align" to align,
            "render" to render,
            "sortable" to false.takeIf { !sortable || !gridSortable },
            "pinned" to pinned,
        )
}

private class Hidden {
    var keys: Set<String> = emptySet()
}

@Composable
fun DsGrid(
    columns: List<GridColumn>,
    rows: List<Any>,
    rowKey: String,
    emptyText: String,
    height: Int? = null,
    onRowClick: ((dynamic) -> Unit)? = null,
    label: String? = null,
    currentKey: String? = null,
    sortable: Boolean = true,
    hiddenKeys: Set<String> = emptySet(),
    onAction: ((String, String) -> Unit)? = null,
) {
    val currentAction by rememberUpdatedState(onAction)
    var element by remember { mutableStateOf<HTMLElement?>(null) }
    val hidden = remember { Hidden() }
    TagElement<HTMLElement>(
        tagName = "ds-grid",
        applyAttrs = {
            if (height != null) attr("height", height.toString())
            if (onRowClick != null) classes("is-clickable")
            if (label != null) attr("aria-label", label)
            ref { mounted ->
                mounted.asDynamic().rowKey = rowKey
                val rowListener: (Event) -> Unit = { event -> onRowClick?.invoke(event.asDynamic().detail.row) }
                mounted.addEventListener("row-click", rowListener)
                val actionListener: (Event) -> Unit = { event ->
                    val button = event.target.asDynamic().closest("[data-action]")
                    if (button != null && button.getAttribute("aria-disabled") != "true") {
                        currentAction?.invoke(button.dataset.action.unsafeCast<String>(), button.dataset.id.unsafeCast<String>())
                    }
                }
                mounted.addEventListener("click", actionListener)
                element = mounted
                onDispose {
                    mounted.removeEventListener("row-click", rowListener)
                    mounted.removeEventListener("click", actionListener)
                    element = null
                }
            }
        },
        content = null,
    )
    val mounted = element
    DisposableEffect(mounted, emptyText) {
        mounted?.setAttribute("empty-text", emptyText)
        onDispose { }
    }
    DisposableEffect(mounted, columns, sortable) {
        if (mounted != null) {
            if (!sortable) mounted.asDynamic().sorts = emptyArray<Any>()
            mounted.asDynamic().columns = columns.map { it.toJs(sortable) }.toTypedArray()
        }
        onDispose { }
    }
    DisposableEffect(mounted, hiddenKeys) {
        if (mounted != null) {
            (hidden.keys - hiddenKeys).forEach { mounted.asDynamic().hideColumn(it, false) }
            (hiddenKeys - hidden.keys).forEach { mounted.asDynamic().hideColumn(it, true) }
            hidden.keys = hiddenKeys
        } else {
            hidden.keys = emptySet()
        }
        onDispose { }
    }
    DisposableEffect(mounted, rows) {
        if (mounted != null) {
            val held = document.activeElement?.takeIf { mounted.contains(it) }?.asDynamic()?.closest("[data-action]")
            mounted.asDynamic().rows = rows.toTypedArray()
            if (held != null) {
                val action = held.dataset.action.unsafeCast<String>()
                val id = held.dataset.id.unsafeCast<String>()
                window.requestAnimationFrame { if (!mounted.contains(document.activeElement)) focusGridAction(mounted, action, id) }
            }
        }
        onDispose { }
    }
    DisposableEffect(mounted, currentKey) {
        if (mounted != null) mounted.asDynamic().current = currentKey
        onDispose { }
    }
}
