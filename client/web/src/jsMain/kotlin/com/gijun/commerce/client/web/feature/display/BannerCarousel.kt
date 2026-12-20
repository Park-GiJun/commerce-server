package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.Promotion
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.platform.formatPeriod
import com.gijun.commerce.client.web.ui.Icon
import com.gijun.commerce.client.web.ui.IconButton
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Img
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun BannerCarousel(banners: List<Promotion>) {
    val index = banners.indexOfFirst { it.promotionId == MainMemory.bannerId }.coerceAtLeast(0)
    val current = banners.getOrNull(index) ?: return

    fun show(to: Int) {
        MainMemory.bannerId = banners[(to + banners.size) % banners.size].promotionId
    }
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
                IconButton("chevron-left", DisplayText.BANNER_PREVIOUS) { show(index - 1) }
                Span({
                    classes("banner-position")
                    attr("aria-live", "polite")
                }) { Text(DisplayText.bannerPosition(index, banners.size)) }
                IconButton("chevron-right", DisplayText.BANNER_NEXT) { show(index + 1) }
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
