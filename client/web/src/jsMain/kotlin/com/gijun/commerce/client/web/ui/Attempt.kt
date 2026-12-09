package com.gijun.commerce.client.web.ui

import com.gijun.commerce.client.core.text.ErrorText
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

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
