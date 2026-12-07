package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlin.js.Promise
import kotlinx.coroutines.await
import org.jetbrains.compose.web.dom.TagElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event

enum class Tone(
    val key: String,
) {
    Info("info"),
    Success("success"),
    Warning("warning"),
    Danger("danger"),
}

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
    fun toJs(): Any =
        dsObject(
            "key" to key,
            "label" to label,
            "width" to width,
            "type" to if (numeric) "number" else null,
            "align" to align,
            "render" to render,
            "sortable" to false.takeIf { !sortable },
            "pinned" to pinned,
        )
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
    onAction: ((String, String) -> Unit)? = null,
) {
    val currentAction by rememberUpdatedState(onAction)
    var element by remember { mutableStateOf<HTMLElement?>(null) }
    TagElement<HTMLElement>(
        tagName = "ds-grid",
        applyAttrs = {
            attr("empty-text", emptyText)
            if (height != null) attr("height", height.toString())
            if (onRowClick != null) classes("is-clickable")
            if (label != null) attr("aria-label", label)
            ref { mounted ->
                mounted.asDynamic().rowKey = rowKey
                mounted.asDynamic().columns = columns.map { it.toJs() }.toTypedArray()
                val rowListener: (Event) -> Unit = { event -> onRowClick?.invoke(event.asDynamic().detail.row) }
                mounted.addEventListener("row-click", rowListener)
                val actionListener: (Event) -> Unit = { event ->
                    val button = event.target.asDynamic().closest("[data-action]")
                    if (button != null) {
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
    DisposableEffect(mounted, rows) {
        if (mounted != null) mounted.asDynamic().rows = rows.toTypedArray()
        onDispose { }
    }
}

fun dsObject(vararg pairs: Pair<String, Any?>): Any {
    val target: dynamic = js("({})")
    pairs.forEach { (key, value) -> if (value != null) target[key] = value }
    return target.unsafeCast<Any>()
}

fun escapeHtml(value: String): String =
    value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

suspend fun confirm(
    title: String,
    message: String,
    confirmText: String,
    cancelText: String,
    tone: Tone = Tone.Info,
): Boolean {
    val elements: dynamic = js("globalThis.DsElements")
    val asked =
        elements.confirm(
            dsObject(
                "title" to title,
                "message" to message,
                "confirmText" to confirmText,
                "cancelText" to cancelText,
                "tone" to tone.key,
            ),
        )
    return asked.unsafeCast<Promise<Boolean>>().await()
}

fun toast(
    message: String,
    tone: Tone = Tone.Info,
) {
    val elements: dynamic = js("globalThis.DsElements")
    elements.toast(message, dsObject("tone" to tone.key))
}
