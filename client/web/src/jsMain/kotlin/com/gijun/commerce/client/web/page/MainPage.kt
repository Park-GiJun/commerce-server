package com.gijun.commerce.client.web.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.Exhibition
import com.gijun.commerce.client.core.model.Promotions
import com.gijun.commerce.client.core.model.RankedProduct
import com.gijun.commerce.client.core.model.Recommendations
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.Backend
import com.gijun.commerce.client.web.CategoryMenu
import com.gijun.commerce.client.web.Router
import com.gijun.commerce.client.web.Session
import com.gijun.commerce.client.web.platform.formatPeriod
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.BannerCarousel
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.DisplayArea
import com.gijun.commerce.client.web.ui.DisplayUnconnected
import com.gijun.commerce.client.web.ui.Icon
import com.gijun.commerce.client.web.ui.Price
import com.gijun.commerce.client.web.ui.ProductShelf
import com.gijun.commerce.client.web.ui.RankMark
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.StripNotice
import com.gijun.commerce.client.web.ui.Thumb
import com.gijun.commerce.client.web.ui.rememberLoad
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.H3
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.Ol
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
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
        icon = "bell",
        load = promotions,
        loadingLabel = DisplayText.LOADING_PROMOTIONS,
        isEmpty = { it.strip == null && it.banners.isEmpty() },
        onRetry = { promotionTry++ },
    ) { loaded -> PromotionArea(loaded) }
    Shortcuts()
    DisplayArea(
        title = DisplayText.EXHIBITIONS,
        icon = "gift",
        load = exhibitions,
        loadingLabel = DisplayText.LOADING_EXHIBITIONS,
        isEmpty = { it.isEmpty() },
        onRetry = { exhibitionTry++ },
    ) { loaded -> loaded.forEach { ExhibitionRow(it) } }
    DisplayArea(
        title = DisplayText.REALTIME,
        icon = "zap",
        load = realtime,
        loadingLabel = DisplayText.LOADING_REALTIME,
        isEmpty = { it.isEmpty() },
        onRetry = { realtimeTry++ },
        sub = DisplayText.REALTIME_SUB,
    ) { loaded -> RealtimeList(loaded) }
    DisplayArea(
        title = DisplayText.POPULAR,
        icon = "flame",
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
            icon = "sparkles",
            load = recommendations,
            loadingLabel = DisplayText.LOADING_RECOMMENDATIONS,
            isEmpty = { it == null || it.items.isEmpty() },
            onRetry = { recommendationTry++ },
            sub = (recommendations as? Load.Ready<Recommendations?>)?.value?.let { DisplayText.basis(it.basis) },
        ) { loaded -> if (loaded != null) ProductShelf(loaded.items) }
    }
    if (nothingToShow(promotions, exhibitions, realtime, popular, recommendations)) {
        Card {
            StateBlock("store", DisplayText.MAIN_EMPTY_TITLE, DisplayText.MAIN_EMPTY_BODY) {
                Button(ShopText.ALL_PRODUCTS, ButtonVariant.Primary, icon = "package") { Router.go(Route.PRODUCTS_URL) }
            }
        }
    }
}

private fun nothingToShow(
    promotions: Load<Promotions>,
    exhibitions: Load<List<Exhibition>>,
    realtime: Load<List<RankedProduct>>,
    popular: Load<List<RankedProduct>>,
    recommendations: Load<Recommendations?>,
): Boolean {
    val shown = (promotions as? Load.Ready)?.value ?: return false
    val picked = (recommendations as? Load.Ready)?.value
    return shown.strip == null &&
        shown.banners.isEmpty() &&
        (exhibitions as? Load.Ready)?.value?.isEmpty() == true &&
        (realtime as? Load.Ready)?.value?.isEmpty() == true &&
        (popular as? Load.Ready)?.value?.isEmpty() == true &&
        recommendations is Load.Ready &&
        picked?.items.isNullOrEmpty()
}

@Composable
private fun PromotionArea(promotions: Promotions) {
    promotions.strip?.let { StripNotice(it) }
    if (promotions.banners.isNotEmpty()) BannerCarousel(promotions.banners)
}

@Composable
private fun Shortcuts() {
    val middles = CategoryMenu.tree.flatMap { it.children }
    Nav({
        classes("shortcuts")
        attr("aria-label", DisplayText.SHORTCUTS)
    }) {
        AppLink(Route.PRODUCTS_URL, "shortcut", "is-all") {
            Icon("package")
            Span { Text(ShopText.ALL_PRODUCTS) }
        }
        middles.forEach { middle -> AppLink(Route.categoryUrl(middle.categoryId), "shortcut") { Span { Text(middle.name) } } }
    }
}

@Composable
private fun ExhibitionRow(exhibition: Exhibition) {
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
        ProductShelf(exhibition.products)
    }
}

@Composable
private fun RealtimeList(ranked: List<RankedProduct>) {
    Ol({ classes("rank-list") }) {
        ranked.forEach { row ->
            Li {
                AppLink(Route.productUrl(row.product.productId), "rank-row") {
                    RankMark(row.rank)
                    Thumb(row.product.imageUrl, "rank-thumb")
                    Span({ classes("rank-name") }) { Text(row.product.name) }
                    Price(row.product.price, "rank-price")
                }
            }
        }
    }
}

@Composable
private fun SignInForRecommendations() {
    Section({
        classes("display-area", "recommend-signin")
        attr("aria-label", DisplayText.RECOMMENDATIONS)
    }) {
        Icon("sparkles")
        Div({ classes("recommend-signin-text") }) {
            P({ classes("display-area-title") }) { Text(DisplayText.RECOMMENDATIONS) }
            P({ classes("display-area-sub") }) { Text(DisplayText.RECOMMENDATIONS_SIGN_IN) }
        }
        Button("로그인", ButtonVariant.Primary, icon = "log-in") { Router.goLogin() }
    }
}
