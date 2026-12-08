package com.gijun.commerce.client.web.page

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.web.Backend
import com.gijun.commerce.client.web.Router
import com.gijun.commerce.client.web.platform.formatPeriod
import com.gijun.commerce.client.web.ui.Breadcrumb
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.DisplayUnconnected
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.ProductShelf
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.rememberLoad
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

@Composable
fun ExhibitionPage(exhibitionId: String) {
    if (!Backend.DEMO_MODE) {
        Breadcrumb(emptyList(), DisplayText.EXHIBITION)
        PageHeader(DisplayText.EXHIBITION)
        DisplayUnconnected(DisplayText.UNCONNECTED_EXHIBITION_BODY)
        return
    }
    DemoExhibitionPage(exhibitionId)
}

@Composable
private fun DemoExhibitionPage(exhibitionId: String) {
    val load = rememberLoad(exhibitionId) { Backend.display.exhibition(exhibitionId) }
    val gone = ((load as? Load.Failed)?.cause as? ApiException)?.errorCode == ApiErrorCode.EXHIBITION_NOT_FOUND
    if (gone) {
        Breadcrumb(emptyList(), DisplayText.EXHIBITION)
        PageHeader(DisplayText.EXHIBITION)
        Card {
            StateBlock("gift", DisplayText.EXHIBITION_GONE_TITLE, DisplayText.EXHIBITION_GONE_BODY) {
                Button("첫 화면", ButtonVariant.Primary, icon = "house") { Router.go(Route.MAIN_URL) }
            }
        }
        return
    }
    Breadcrumb(emptyList(), (load as? Load.Ready)?.value?.title ?: DisplayText.EXHIBITION)
    LoadView(load, DisplayText.EXHIBITION_LOADING) { exhibition ->
        PageHeader(exhibition.title, exhibition.description.ifEmpty { null })
        P({ classes("exhibition-period") }) {
            Text(formatPeriod(exhibition.startsAtMillis, exhibition.endsAtMillis) + " · " + DisplayText.productCount(exhibition.products.size))
        }
        ProductShelf(exhibition.products)
    }
}
