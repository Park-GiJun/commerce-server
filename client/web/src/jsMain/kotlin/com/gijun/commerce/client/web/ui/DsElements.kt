package com.gijun.commerce.client.web.ui

import kotlin.js.Promise
import kotlinx.coroutines.await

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

fun toast(
    message: String,
    tone: Tone = Tone.Info,
) {
    val elements: dynamic = js("globalThis.DsElements")
    elements.toast(message, dsObject("tone" to tone.key))
}
