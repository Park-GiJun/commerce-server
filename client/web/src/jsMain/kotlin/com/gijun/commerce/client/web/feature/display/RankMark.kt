package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.text.DisplayText
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private const val TOP_RANKS = 3

@Composable
fun RankMark(rank: Int) {
    Span({
        classes("rank-mark")
        if (rank <= TOP_RANKS) classes("is-top")
    }) {
        Span({ attr("aria-hidden", "true") }) { Text(rank.toString()) }
        Span({ classes("sr-only") }) { Text(DisplayText.rank(rank)) }
    }
}
