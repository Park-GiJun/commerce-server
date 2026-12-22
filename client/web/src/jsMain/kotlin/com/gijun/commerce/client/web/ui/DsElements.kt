package com.gijun.commerce.client.web.ui

import kotlin.js.Promise
import kotlinx.coroutines.await

private const val ACTION_DURATION_MILLIS = 10_000

enum class Tone(
    val key: String,
) {
    Info("info"),
    Success("success"),
    Warning("warning"),
    Danger("danger"),
}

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

class ToastAction(
    val label: String,
    val onClick: () -> Unit,
)

fun toast(
    message: String,
    tone: Tone = Tone.Info,
    action: ToastAction? = null,
): () -> Unit {
    val elements: dynamic = js("globalThis.DsElements")
    val button = action?.let { dsObject("label" to it.label, "onClick" to it.onClick) }
    val duration = action?.let { ACTION_DURATION_MILLIS }
    val dismiss = elements.toast(message, dsObject("tone" to tone.key, "action" to button, "duration" to duration))
    return { dismiss() }
}
