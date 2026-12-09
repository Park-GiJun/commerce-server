package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.Promotions
import com.gijun.commerce.client.core.model.Recommendations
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
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.Text

private const val RANKING_SIZE = 10
private const val RECOMMENDATION_SIZE = 10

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
    var promotionTry by remember { mutableStateOf(0) }
    var exhibitionTry by remember { mutableStateOf(0) }
    var realtimeTry by remember { mutableStateOf(0) }
    var popularTry by remember { mutableStateOf(0) }
    var recommendationTry by remember { mutableStateOf(0) }
    val promotions = rememberLoad(promotionTry) { Backend.display.promotions() }
    val exhibitions = rememberLoad(exhibitionTry) { Backend.display.exhibitions() }
    val realtime = rememberLoad(realtimeTry) { Backend.display.realtimeRanking(RANKING_SIZE) }
    val popular = rememberLoad(popularTry) { Backend.display.popularRanking(RANKING_SIZE) }
    val recommendations =
        rememberLoad(recommendationTry, email) { if (email == null) null else Backend.display.recommendations(RECOMMENDATION_SIZE) }

    H1({ classes("sr-only") }) { Text(ShopText.NAME) }
    DisplayArea(
        title = DisplayText.PROMOTION,
        load = promotions,
        loadingLabel = DisplayText.LOADING_PROMOTIONS,
        isEmpty = { it.strip == null && it.banners.isEmpty() },
        onRetry = { promotionTry++ },
    ) { loaded -> PromotionArea(loaded) }
    Shortcuts()
    DisplayArea(
        title = DisplayText.EXHIBITIONS,
        load = exhibitions,
        loadingLabel = DisplayText.LOADING_EXHIBITIONS,
        isEmpty = { it.isEmpty() },
        onRetry = { exhibitionTry++ },
    ) { loaded -> loaded.forEach { ExhibitionRow(it) } }
    DisplayArea(
        title = DisplayText.REALTIME,
        load = realtime,
        loadingLabel = DisplayText.LOADING_REALTIME,
        isEmpty = { it.isEmpty() },
        onRetry = { realtimeTry++ },
        sub = DisplayText.REALTIME_SUB,
    ) { loaded -> RealtimeList(loaded) }
    DisplayArea(
        title = DisplayText.POPULAR,
        load = popular,
        loadingLabel = DisplayText.LOADING_POPULAR,
        isEmpty = { it.isEmpty() },
        onRetry = { popularTry++ },
        sub = DisplayText.POPULAR_SUB,
    ) { loaded -> ProductShelf(loaded.map { it.product }, loaded.map { it.rank }) }
    if (email == null) {
        SignInForRecommendations()
    } else {
        DisplayArea(
            title = DisplayText.RECOMMENDATIONS,
            load = recommendations,
            loadingLabel = DisplayText.LOADING_RECOMMENDATIONS,
            isEmpty = { it == null || it.items.isEmpty() },
            onRetry = { recommendationTry++ },
            sub = (recommendations as? Load.Ready<Recommendations?>)?.value?.let { DisplayText.basis(it.basis) },
        ) { loaded -> if (loaded != null) ProductShelf(loaded.items) }
    }
    if (MainDisplay.nothingToShow(promotions, exhibitions, realtime, popular, recommendations)) {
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
