package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.contract.DisplayRules
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.app.Session
import com.gijun.commerce.client.web.feature.common.DisplayUnconnected
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.rememberLoad
import com.gijun.commerce.client.web.ui.rememberRetry
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

private const val CARD_HEADING = 2

@Composable
fun RecommendationsPage() {
    if (!Backend.DEMO_MODE) {
        PageHeader(DisplayText.RECOMMENDATIONS)
        DisplayUnconnected(DisplayText.UNCONNECTED_PAGE_BODY)
        return
    }
    val retry = rememberRetry()
    val load = rememberLoad(Session.email, retry.turn) { Backend.display.recommendations(DisplayRules.RANKING_SIZE_MAX) }
    val found = (load as? Load.Ready)?.value?.takeIf { it.items.isNotEmpty() }

    PageHeader(DisplayText.RECOMMENDATIONS, found?.let { DisplayText.basis(it.basis) })
    LoadView(load, DisplayText.LOADING_RECOMMENDATIONS, retry::again) { loaded ->
        if (loaded.items.isEmpty()) {
            Card {
                StateBlock("sparkles", DisplayText.RECOMMENDATIONS_EMPTY_TITLE, DisplayText.RECOMMENDATIONS_EMPTY_BODY) {
                    Button(ShopText.ALL_PRODUCTS, ButtonVariant.Primary, icon = "package") { Router.go(Route.PRODUCTS_URL) }
                }
            }
        } else {
            ProductShelf(loaded.items, CARD_HEADING)
            P({ classes("more-end") }) { Text(ShopText.allSeen(loaded.items.size)) }
        }
    }
}
