package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.DisplayProduct
import com.gijun.commerce.client.core.model.Promotion
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.admin.promotion.badge
import com.gijun.commerce.client.web.feature.common.Price
import com.gijun.commerce.client.web.feature.common.Thumb
import com.gijun.commerce.client.web.platform.formatPeriod
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.Icon
import com.gijun.commerce.client.web.ui.IconButton
import com.gijun.commerce.client.web.ui.Spinner
import com.gijun.commerce.client.web.ui.StateBlock
import org.jetbrains.compose.web.dom.A
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Img
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

private const val INTERNAL_PREFIX = "/"

@Composable
fun DisplayUnconnected(
    body: String,
    toProducts: Boolean = true,
) {
    Card {
        Div({ attr("role", "status") }) {
            StateBlock("plug", DisplayText.UNCONNECTED_TITLE, body) {
                if (toProducts) Button(ShopText.ALL_PRODUCTS, ButtonVariant.Primary, icon = "package") { Router.go(Route.PRODUCTS_URL) }
            }
        }
    }
}

@Composable
fun <T> DisplayArea(
    title: String,
    load: Load<T>,
    loadingLabel: String,
    isEmpty: (T) -> Boolean,
    onRetry: () -> Unit,
    sub: String? = null,
    content: @Composable (T) -> Unit,
) {
    if (load is Load.Ready && isEmpty(load.value)) return
    Section({
        classes("display-area")
        attr("aria-label", title)
    }) {
        Div({ classes("display-area-head") }) {
            H2({ classes("display-area-title") }) { Text(title) }
            val shownSub = if (load is Load.Ready) sub else null
            if (shownSub != null) P({ classes("display-area-sub") }) { Text(shownSub) }
        }
        when (load) {
            is Load.Loading -> Div({ classes("display-area-state") }) { Spinner(loadingLabel) }
            is Load.Failed ->
                Div({
                    classes("display-area-state", "is-danger")
                    attr("role", "alert")
                }) {
                    Icon("circle-alert")
                    Span { Text(DisplayText.failed(title) + ". " + load.message) }
                    Button(DisplayText.RETRY, ButtonVariant.Secondary, icon = "refresh-cw", small = true) { onRetry() }
                }
            is Load.Ready -> content(load.value)
        }
    }
}

@Composable
fun DisplayLink(
    url: String?,
    vararg classNames: String,
    content: @Composable () -> Unit,
) {
    when {
        url == null -> Div({ classes(*classNames) }) { content() }
        url.startsWith(INTERNAL_PREFIX) -> AppLink(url, *classNames) { content() }
        else ->
            A(href = url, attrs = {
                classes(*classNames)
                attr("rel", "noopener noreferrer")
            }) { content() }
    }
}

@Composable
fun StripNotice(strip: Promotion) {
    Div({
        classes("strip")
        attr("role", "note")
        attr("aria-label", DisplayText.STRIP_LABEL)
    }) {
        DisplayLink(strip.linkUrl, "strip-inner") {
            Span({ classes("strip-text") }) { Text(strip.title) }
            if (strip.linkUrl != null) Icon("chevron-right")
        }
    }
}

@Composable
fun BannerCarousel(banners: List<Promotion>) {
    var index by remember(banners) { mutableStateOf(0) }
    val current = banners.getOrNull(index) ?: return
    Section({
        classes("banner")
        attr("aria-roledescription", "carousel")
        attr("aria-label", DisplayText.BANNERS)
    }) {
        DisplayLink(current.linkUrl, "banner-slide") {
            BannerImage(current.imageUrl)
            Div({ classes("banner-text") }) {
                P({ classes("banner-title") }) { Text(current.title) }
                P({ classes("banner-period") }) { Text(formatPeriod(current.startsAtMillis, current.endsAtMillis)) }
                if (current.linkUrl != null) {
                    Span({ classes("banner-go") }) {
                        Text(DisplayText.BANNER_GO)
                        Icon("arrow-right")
                    }
                }
            }
        }
        if (banners.size > 1) {
            Div({ classes("banner-controls") }) {
                IconButton("chevron-left", DisplayText.BANNER_PREVIOUS) { index = (index + banners.size - 1) % banners.size }
                Span({
                    classes("banner-position")
                    attr("aria-live", "polite")
                }) { Text(DisplayText.bannerPosition(index, banners.size)) }
                IconButton("chevron-right", DisplayText.BANNER_NEXT) { index = (index + 1) % banners.size }
            }
        }
    }
}

@Composable
private fun BannerImage(imageUrl: String?) {
    var failed by remember(imageUrl) { mutableStateOf(false) }
    if (imageUrl == null || failed) return
    Img(src = Backend.imageSrc(imageUrl), alt = "") {
        classes("banner-image")
        attr("decoding", "async")
        addEventListener("error") { failed = true }
    }
}

@Composable
fun ProductShelf(
    products: List<DisplayProduct>,
    ranks: List<Int>? = null,
) {
    Ul({ classes("product-grid", "shelf") }) {
        products.forEachIndexed { index, product -> Li { ShelfCard(product, ranks?.getOrNull(index)) } }
    }
}

@Composable
private fun ShelfCard(
    product: DisplayProduct,
    rank: Int?,
) {
    val shipping = SalesText.shippingFee(product.price)
    AppLink(Route.productUrl(product.productId), "product-card") {
        Div({ classes("shelf-image") }) {
            Thumb(product.imageUrl, "product-card-image")
            if (rank != null) RankMark(rank)
        }
        Div({ classes("product-card-body") }) {
            P({ classes("product-card-name") }) { Text(product.name) }
            Div({ classes("product-card-foot") }) {
                Price(product.price)
                if (shipping == SalesText.FREE_SHIPPING) {
                    Span({ classes("ds-badge", "ds-badge-success") }) { Text(shipping) }
                } else {
                    Span({ classes("product-card-ship") }) { Text(shipping) }
                }
            }
        }
    }
}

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

private const val TOP_RANKS = 3
