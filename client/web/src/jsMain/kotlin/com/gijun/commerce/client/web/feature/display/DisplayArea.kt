package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Icon
import com.gijun.commerce.client.web.ui.Spinner
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

enum class DisplaySlot(
    val className: String,
) {
    Banner("is-banner"),
    Exhibition("is-exhibition"),
    Ranking("is-ranking"),
    Shelf("is-shelf"),
}

@Composable
fun <T> DisplayArea(
    title: String,
    load: Load<T>,
    loadingLabel: String,
    slot: DisplaySlot,
    isEmpty: (T) -> Boolean,
    onRetry: () -> Unit,
    sub: String? = null,
    titleHidden: Boolean = false,
    content: @Composable (T) -> Unit,
) {
    if (load is Load.Ready && isEmpty(load.value)) return
    Section({
        classes("display-area")
        attr("aria-label", title)
    }) {
        if (titleHidden) {
            H2({ classes("sr-only") }) { Text(title) }
        } else {
            Div({ classes("display-area-head") }) {
                H2({ classes("display-area-title") }) { Text(title) }
                val shownSub = if (load is Load.Ready) sub else null
                if (shownSub != null) P({ classes("display-area-sub") }) { Text(shownSub) }
            }
        }
        when (load) {
            is Load.Loading -> Div({ classes("display-area-state", "display-area-slot", slot.className) }) { Spinner(loadingLabel) }
            is Load.Failed ->
                Div({
                    classes("display-area-state", "is-danger")
                    attr("role", "alert")
                }) {
                    Icon("circle-alert")
                    Span { Text(DisplayText.failed(title, load.message)) }
                    Button(ErrorText.RETRY, ButtonVariant.Secondary, icon = "refresh-cw", small = true) { onRetry() }
                }
            is Load.Ready -> content(load.value)
        }
    }
}
