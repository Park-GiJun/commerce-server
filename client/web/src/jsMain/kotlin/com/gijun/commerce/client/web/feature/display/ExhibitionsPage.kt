package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.Exhibition
import com.gijun.commerce.client.core.model.Promotion
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.common.DisplayUnconnected
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.rememberLoad
import com.gijun.commerce.client.web.ui.rememberRetry
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Ul

@Composable
fun ExhibitionsPage() {
    PageHeader(DisplayText.PROMOTIONS_AND_EXHIBITIONS, DisplayText.PROMOTIONS_AND_EXHIBITIONS_SUB.takeIf { Backend.DEMO_MODE })
    if (!Backend.DEMO_MODE) {
        DisplayUnconnected(DisplayText.UNCONNECTED_PAGE_BODY)
        return
    }
    val bannerRetry = rememberRetry()
    val exhibitionRetry = rememberRetry()
    val banners = rememberLoad(bannerRetry.turn) { Backend.display.promotions().banners }
    val exhibitions = rememberLoad(exhibitionRetry.turn) { Backend.display.exhibitions() }

    DisplayArea(
        title = DisplayText.PROMOTION,
        load = banners,
        loadingLabel = DisplayText.LOADING_PROMOTIONS,
        slot = DisplaySlot.Banner,
        isEmpty = { it.isEmpty() },
        onRetry = bannerRetry::again,
    ) { loaded -> BannerList(loaded) }
    DisplayArea(
        title = DisplayText.EXHIBITIONS,
        load = exhibitions,
        loadingLabel = DisplayText.LOADING_EXHIBITIONS,
        slot = DisplaySlot.Exhibition,
        isEmpty = { it.isEmpty() },
        onRetry = exhibitionRetry::again,
    ) { loaded -> ExhibitionList(loaded) }
    if (banners.isEmptyList() && exhibitions.isEmptyList()) {
        Card {
            StateBlock("gift", DisplayText.DISPLAY_EMPTY_TITLE, DisplayText.DISPLAY_EMPTY_BODY) {
                Button(ShopText.ALL_PRODUCTS, ButtonVariant.Primary, icon = "package") { Router.go(Route.PRODUCTS_URL) }
            }
        }
    }
}

private fun Load<List<*>>.isEmptyList(): Boolean = this is Load.Ready && value.isEmpty()

@Composable
private fun BannerList(banners: List<Promotion>) {
    Ul({ classes("banner-list") }) {
        banners.forEach { banner -> Li({ classes("banner") }) { BannerSlide(banner) } }
    }
}

@Composable
private fun ExhibitionList(exhibitions: List<Exhibition>) {
    Ul({ classes("exhibition-list") }) {
        exhibitions.forEach { exhibition -> Li { ExhibitionRow(exhibition) } }
    }
}
