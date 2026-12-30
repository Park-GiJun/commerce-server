package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.nav.RankingKind
import com.gijun.commerce.client.core.nav.RankingParams
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.UiText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Icon
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.delay
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button as HtmlButton
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event

private const val ROTATE_MILLIS = 3000L
private const val ROOT = "popular-ticker"
private const val BUTTON = "popular-ticker-button"
private const val PANEL_ID = "popular-panel"
private const val REDUCED_MOTION = "(prefers-reduced-motion: reduce)"
private const val MOUSE = "mouse"

@Composable
fun PopularTicker(refreshKey: Any?) {
    if (!Backend.DEMO_MODE) return
    val ranked = (PopularRanking.load as? Load.Ready)?.value.orEmpty()
    var hovered by remember { mutableStateOf(false) }
    var pinned by remember { mutableStateOf(false) }
    var turn by remember { mutableStateOf(0) }
    val open = hovered || pinned

    fun close() {
        hovered = false
        pinned = false
    }
    LaunchedEffect(refreshKey) {
        close()
        PopularRanking.refresh()
    }
    LaunchedEffect(ranked.size, open) {
        if (open || ranked.size < 2 || window.matchMedia(REDUCED_MOTION).matches) return@LaunchedEffect
        while (true) {
            delay(ROTATE_MILLIS)
            turn = (turn + 1) % ranked.size
        }
    }
    DisposableEffect(pinned) {
        val closeOutside: (Event) -> Unit = { event ->
            if (event.target.asDynamic().closest(".$ROOT") == null) pinned = false
        }
        if (pinned) document.addEventListener("click", closeOutside)
        onDispose { document.removeEventListener("click", closeOutside) }
    }
    val shown = ranked.getOrNull(turn % ranked.size.coerceAtLeast(1)) ?: return

    Div({
        classes(ROOT)
        addEventListener("pointerenter") { event -> if (event.nativeEvent.asDynamic().pointerType == MOUSE) hovered = true }
        addEventListener("pointerleave") { hovered = false }
        addEventListener("focusout") { event ->
            val next = event.nativeEvent.asDynamic().relatedTarget
            if (next != null && next.closest(".$ROOT") == null) pinned = false
        }
        onKeyDown { event ->
            if (event.key != "Escape" || !open) return@onKeyDown
            event.stopPropagation()
            close()
            document.querySelector(".$BUTTON").unsafeCast<HTMLElement?>()?.focus()
        }
    }) {
        HtmlButton({
            classes(BUTTON)
            type(ButtonType.Button)
            attr("aria-label", DisplayText.POPULAR_OPEN)
            attr("aria-expanded", open.toString())
            attr("aria-controls", PANEL_ID)
            onClick { pinned = !pinned }
        }) {
            Icon("trending-up")
            Span({ classes("popular-ticker-label") }) { Text(DisplayText.POPULAR) }
            Span({ classes("popular-ticker-window") }) {
                key(shown.product.productId) {
                    Span({ classes("popular-ticker-item") }) {
                        Span({ classes("popular-ticker-rank") }) { Text(shown.rank.toString()) }
                        Span({ classes("popular-ticker-name") }) { Text(shown.product.name) }
                    }
                }
            }
            Icon(if (open) "chevron-up" else "chevron-down")
        }
        if (open) {
            Div({
                id(PANEL_ID)
                classes("popular-panel")
                onClick { event -> if (event.target.asDynamic().closest("a") != null) close() }
            }) {
                Div({ classes("popular-panel-head") }) {
                    P({ classes("popular-panel-title") }) { Text(DisplayText.POPULAR) }
                    P({ classes("display-area-sub") }) { Text(DisplayText.POPULAR_SUB) }
                    AppLink(RankingParams(RankingKind.POPULAR).toUrl(), "card-more", "display-area-more") {
                        Span({ classes("sr-only") }) { Text(DisplayText.POPULAR + " ") }
                        Span { Text(UiText.MORE) }
                        Icon("chevron-right")
                    }
                }
                RankList(ranked, "popular-list")
            }
        }
    }
}
