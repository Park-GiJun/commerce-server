package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.Promotions
import com.gijun.commerce.client.core.model.Recommendations
import com.gijun.commerce.client.core.nav.RankingKind
import com.gijun.commerce.client.core.nav.RankingParams
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.MainDisplay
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
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.rememberLoad
import com.gijun.commerce.client.web.ui.rememberRetry
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.Text

private const val RANKING_SIZE = 10
private const val RECOMMENDATION_SIZE = 10
private const val CARD_HEADING = 3

@Composable
fun MainPage() {
    if (!Backend.DEMO_MODE) {
        H1({ classes("sr-only") }) { Text(ShopText.NAME) }
        DisplayUnconnected(DisplayText.UNCONNECTED_MAIN_BODY)
        Shortcuts()
        return
    }
    DemoMainPage()
}

@Composable
private fun DemoMainPage() {
    val email = Session.email
    val promotionRetry = rememberRetry()
    val exhibitionRetry = rememberRetry()
    val realtimeRetry = rememberRetry()
    val recommendationRetry = rememberRetry()
    val promotions = rememberLoad(promotionRetry.turn) { Backend.display.promotions() }
    val exhibitions = rememberLoad(exhibitionRetry.turn) { Backend.display.exhibitions() }
    val realtime = rememberLoad(realtimeRetry.turn) { Backend.display.realtimeRanking(RANKING_SIZE) }
    val recommendations =
        rememberLoad(recommendationRetry.turn, email) {
            if (email == null) null else Backend.display.recommendations(RECOMMENDATION_SIZE)
        }

    H1({ classes("sr-only") }) { Text(ShopText.NAME) }
    DisplayArea(
        title = DisplayText.PROMOTION,
        load = promotions,
        loadingLabel = DisplayText.LOADING_PROMOTIONS,
        slot = DisplaySlot.Banner,
        isEmpty = { it.strip == null && it.banners.isEmpty() },
        onRetry = promotionRetry::again,
        titleHidden = true,
    ) { loaded -> PromotionArea(loaded) }
    Shortcuts()
    DisplayArea(
        title = DisplayText.EXHIBITIONS,
        load = exhibitions,
        loadingLabel = DisplayText.LOADING_EXHIBITIONS,
        slot = DisplaySlot.Exhibition,
        isEmpty = { it.isEmpty() },
        onRetry = exhibitionRetry::again,
        moreUrl = Route.EXHIBITIONS_URL,
    ) { loaded -> ExhibitionTabs(loaded) }
    DisplayArea(
        title = DisplayText.REALTIME,
        load = realtime,
        loadingLabel = DisplayText.LOADING_REALTIME,
        slot = DisplaySlot.Ranking,
        isEmpty = { it.isEmpty() },
        onRetry = realtimeRetry::again,
        sub = DisplayText.REALTIME_SUB,
        moreUrl = RankingParams(RankingKind.REALTIME).toUrl(),
    ) { loaded -> RankList(loaded) }
    if (email == null) {
        SignInForRecommendations()
    } else {
        DisplayArea(
            title = DisplayText.RECOMMENDATIONS,
            load = recommendations,
            loadingLabel = DisplayText.LOADING_RECOMMENDATIONS,
            slot = DisplaySlot.Shelf,
            isEmpty = { it == null || it.items.isEmpty() },
            onRetry = recommendationRetry::again,
            moreUrl = Route.RECOMMENDATIONS_URL,
            sub = (recommendations as? Load.Ready<Recommendations?>)?.value?.let { DisplayText.basis(it.basis) },
        ) { loaded -> if (loaded != null) ProductShelf(loaded.items, CARD_HEADING) }
    }
    if (MainDisplay.nothingToShow(promotions, exhibitions, realtime, PopularRanking.load, recommendations)) {
        Card {
            StateBlock("store", DisplayText.MAIN_EMPTY_TITLE, DisplayText.MAIN_EMPTY_BODY) {
                Button(ShopText.ALL_PRODUCTS, ButtonVariant.Primary, icon = "package") { Router.go(Route.PRODUCTS_URL) }
            }
        }
    }
}

@Composable
private fun PromotionArea(promotions: Promotions) {
    promotions.strip?.let { StripNotice(it) }
    if (promotions.banners.isNotEmpty()) BannerCarousel(promotions.banners)
}
