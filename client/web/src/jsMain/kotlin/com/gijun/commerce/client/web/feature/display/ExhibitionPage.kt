package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.common.Breadcrumb
import com.gijun.commerce.client.web.feature.common.Crumb
import com.gijun.commerce.client.web.feature.common.DisplayUnconnected
import com.gijun.commerce.client.web.platform.formatPeriod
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
private val LIST_CRUMB = Crumb(DisplayText.PROMOTIONS_AND_EXHIBITIONS, Route.EXHIBITIONS_URL)

@Composable
fun ExhibitionPage(exhibitionId: String) {
    if (!Backend.DEMO_MODE) {
        Breadcrumb(listOf(Crumb(DisplayText.EXHIBITION)))
        PageHeader(DisplayText.EXHIBITION)
        DisplayUnconnected(DisplayText.UNCONNECTED_EXHIBITION_BODY)
        return
    }
    DemoExhibitionPage(exhibitionId)
}

@Composable
private fun DemoExhibitionPage(exhibitionId: String) {
    val retry = rememberRetry()
    val load = rememberLoad(exhibitionId, retry.turn) { Backend.display.exhibition(exhibitionId) }
    val gone = ((load as? Load.Failed)?.cause as? ApiException)?.errorCode == ApiErrorCode.EXHIBITION_NOT_FOUND
    if (gone) {
        Breadcrumb(listOf(LIST_CRUMB, Crumb(DisplayText.EXHIBITION)))
        PageHeader(DisplayText.EXHIBITION)
        Card {
            StateBlock("gift", DisplayText.EXHIBITION_GONE_TITLE, DisplayText.EXHIBITION_GONE_BODY) {
                Button(DisplayText.PROMOTIONS_AND_EXHIBITIONS, ButtonVariant.Primary, icon = "gift") { Router.go(Route.EXHIBITIONS_URL) }
            }
        }
        return
    }
    Breadcrumb(listOf(LIST_CRUMB, Crumb((load as? Load.Ready)?.value?.title ?: DisplayText.EXHIBITION)))
    LoadView(load, DisplayText.EXHIBITION_LOADING, retry::again) { exhibition ->
        PageHeader(exhibition.title, exhibition.description.ifEmpty { null })
        P({ classes("exhibition-period") }) {
            Text(formatPeriod(exhibition.startsAtMillis, exhibition.endsAtMillis) + " · " + DisplayText.productCount(exhibition.products.size))
        }
        ProductShelf(exhibition.products, CARD_HEADING)
    }
}
