package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.Promotion
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.web.ui.IconButton
import org.jetbrains.compose.web.dom.Div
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
        BannerSlide(current)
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
