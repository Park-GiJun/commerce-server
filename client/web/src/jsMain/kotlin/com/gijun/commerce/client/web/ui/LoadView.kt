package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.state.Listed
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.state.listed
import com.gijun.commerce.client.core.text.ErrorText
import org.jetbrains.compose.web.dom.Div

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

class Retry {
    var turn by mutableStateOf(0)
        private set

    fun again() {
        turn++
    }
}

@Composable
fun rememberRetry(): Retry = remember { Retry() }

@Composable
fun <T> LoadView(
    load: Load<T>,
    loadingLabel: String,
    onRetry: (() -> Unit)? = null,
    content: @Composable (T) -> Unit,
) {
    when (load) {
        is Load.Loading -> Div({ classes("state") }) { Spinner(loadingLabel) }
        is Load.Failed ->
            StateBlock("circle-alert", ErrorText.LOAD_FAILED, load.message, danger = true) {
                if (onRetry != null) Button(ErrorText.RETRY, ButtonVariant.Secondary, icon = "refresh-cw") { onRetry() }
            }
        is Load.Ready -> content(load.value)
    }
}

private class Kept<K, T> {
    var last: Listed<K, T>? = null
}

@Composable
fun <K, T> ListLoadView(
    key: K,
    load: Load<T>,
    loadingLabel: String,
    onRetry: (() -> Unit)? = null,
    content: @Composable (K, T) -> Unit,
) {
    val kept = remember { Kept<K, T>() }
    val shown = load.listed(key, kept.last)
    SideEffect { kept.last = shown }
    if (shown == null) {
        LoadView(load, loadingLabel, onRetry) {}
        return
    }
    val stale = load is Load.Loading
    val slow = rememberSlow(stale)
    Div({
        classes("load-list")
        if (slow) classes("is-stale")
        if (stale) attr("aria-busy", "true")
    }) {
        Div({
            classes("load-list-body")
            if (stale) attr("inert", "")
        }) { content(shown.key, shown.value) }
    }
}
