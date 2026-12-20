package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.text.ErrorText
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class SubmitState(
    private val scope: CoroutineScope,
) {
    var submitted by mutableStateOf(false)
        private set

    var busy by mutableStateOf(false)
        private set

    var failure by mutableStateOf<String?>(null)
        private set

    fun submit(
        firstInvalidId: String? = null,
        action: suspend () -> Unit,
    ) {
        submitted = true
        if (firstInvalidId != null) {
            focusById(firstInvalidId)
            return
        }
        if (busy) return
        busy = true
        failure = null
        scope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failure = ErrorText.of(e)
            } finally {
                busy = false
            }
        }
    }

    fun reset() {
        submitted = false
        failure = null
    }
}

@Composable
fun rememberSubmitState(vararg keys: Any?): SubmitState {
    val scope = rememberCoroutineScope()
    return remember(*keys) { SubmitState(scope) }
}
