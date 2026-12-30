package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.contract.DisplayRules
import com.gijun.commerce.client.core.model.RankedProduct
import com.gijun.commerce.client.core.nav.RankingKind
import com.gijun.commerce.client.core.nav.RankingParams
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.common.DisplayUnconnected
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.ChipLink
import com.gijun.commerce.client.web.ui.FilterChips
import com.gijun.commerce.client.web.ui.ListLoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.rememberLoad
import com.gijun.commerce.client.web.ui.rememberRetry
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

private const val CARD_HEADING = 2

@Composable
fun RankingsPage() {
    if (!Backend.DEMO_MODE) {
        PageHeader(DisplayText.RANKINGS)
        DisplayUnconnected(DisplayText.UNCONNECTED_PAGE_BODY)
        return
    }
    val kind = RankingParams.parse(Router.search).kind
    val retry = rememberRetry()
    val load = rememberLoad(kind, retry.turn) { ranking(kind) }

    PageHeader(DisplayText.RANKINGS, DisplayText.rankingSub(kind))
    FilterChips(
        DisplayText.RANKING_KIND,
        RankingKind.entries.map { ChipLink(DisplayText.ranking(it), RankingParams(it).toUrl(), current = it == kind) },
    )
    ListLoadView(kind, load, DisplayText.RANKING_LOADING, retry::again) { shown, ranked ->
        if (ranked.isEmpty()) {
            RankingEmpty(shown)
        } else {
            RankedShelf(ranked, CARD_HEADING)
            P({ classes("more-end") }) { Text(DisplayText.rankingEnd(ranked.size)) }
        }
    }
}

private suspend fun ranking(kind: RankingKind): List<RankedProduct> =
    when (kind) {
        RankingKind.POPULAR -> Backend.display.popularRanking(DisplayRules.RANKING_SIZE_MAX)
        RankingKind.REALTIME -> Backend.display.realtimeRanking(DisplayRules.RANKING_SIZE_MAX)
    }

@Composable
private fun RankingEmpty(kind: RankingKind) {
    Card {
        StateBlock("trending-up", DisplayText.rankingEmptyTitle(kind), DisplayText.rankingEmptyBody(kind)) {
            when (kind) {
                RankingKind.POPULAR ->
                    Button(ShopText.ALL_PRODUCTS, ButtonVariant.Primary, icon = "package") { Router.go(Route.PRODUCTS_URL) }
                RankingKind.REALTIME ->
                    Button(DisplayText.POPULAR, ButtonVariant.Primary, icon = "trending-up") {
                        Router.go(RankingParams(RankingKind.POPULAR).toUrl())
                    }
            }
        }
    }
}
