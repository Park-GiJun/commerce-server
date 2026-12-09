package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.state.Load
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

@Composable
fun <T> LoadView(
    load: Load<T>,
    loadingLabel: String,
    content: @Composable (T) -> Unit,
) {
    when (load) {
        is Load.Loading -> Div({ classes("state") }) { Spinner(loadingLabel) }
        is Load.Failed -> StateBlock("circle-alert", "불러오지 못했습니다", load.message, danger = true)
        is Load.Ready -> content(load.value)
    }
}
