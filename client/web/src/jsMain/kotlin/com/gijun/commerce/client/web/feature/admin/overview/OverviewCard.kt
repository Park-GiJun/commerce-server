package com.gijun.commerce.client.web.feature.admin.overview

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.rule.Tally
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.core.text.OverviewText
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Icon
import com.gijun.commerce.client.web.ui.Spinner
import com.gijun.commerce.client.web.ui.rememberLoad
import com.gijun.commerce.client.web.ui.rememberRetry
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

internal class OverviewItem<T>(
    val title: String,
    val icon: String,
    val url: String,
    val unit: String,
    val none: String,
    val name: (T) -> String,
    val load: suspend () -> Tally<T>,
)

@Composable
internal fun <T> OverviewCard(item: OverviewItem<T>) {
    val retry = rememberRetry()
    val load = rememberLoad(item.url, retry.turn) { item.load() }
    Div({ classes("card", "overview-card") }) {
        Div({ classes("overview-head") }) {
            Icon(item.icon, "overview-icon")
            H2({ classes("overview-title") }) {
                AppLink(item.url, "overview-link") { Text(item.title) }
            }
            Icon("chevron-right", "overview-go")
        }
        when (load) {
            is Load.Loading -> Spinner(OverviewText.loading(item.title))
            is Load.Failed ->
                Div({
                    classes("overview-failed")
                    attr("role", "alert")
                }) {
                    Span { Text(load.message) }
                    Button(ErrorText.RETRY, ButtonVariant.Secondary, icon = "refresh-cw", small = true) { retry.again() }
                }
            is Load.Ready -> {
                val tally = load.value
                P({
                    classes("overview-count")
                    if (tally.count == 0) classes("is-none")
                }) { Text(OverviewText.count(tally, item.unit)) }
                P({ classes("overview-detail") }) {
                    Text(OverviewText.detail(tally, tally.found.map(item.name), item.none, item.unit))
                }
            }
        }
    }
}
