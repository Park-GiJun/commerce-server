package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.Exhibition
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.web.platform.formatPeriod
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Icon
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H3
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private const val CARD_HEADING = 4

@Composable
fun ExhibitionRow(exhibition: Exhibition) {
    val url = Route.exhibitionUrl(exhibition.exhibitionId)
    Section({ classes("exhibition-row") }) {
        Div({ classes("exhibition-head") }) {
            Div({ classes("exhibition-head-text") }) {
                H3({ classes("exhibition-title") }) { AppLink(url) { Text(exhibition.title) } }
                if (exhibition.description.isNotEmpty()) P({ classes("exhibition-description") }) { Text(exhibition.description) }
                P({ classes("exhibition-period") }) { Text(formatPeriod(exhibition.startsAtMillis, exhibition.endsAtMillis)) }
            }
            AppLink(url, "ds-button", "ds-button-secondary", "ds-button-sm", "exhibition-more") {
                Span { Text(DisplayText.EXHIBITION_MORE) }
                Span({ classes("sr-only") }) { Text(": " + exhibition.title) }
                Icon("chevron-right")
            }
        }
        ProductShelf(exhibition.products, CARD_HEADING)
    }
}
