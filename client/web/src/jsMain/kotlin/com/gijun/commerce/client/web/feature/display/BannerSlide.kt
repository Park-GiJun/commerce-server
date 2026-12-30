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
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Img
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun BannerSlide(promotion: Promotion) {
    DisplayLink(promotion.linkUrl, "banner-slide") {
        BannerImage(promotion.imageUrl)
        Div({ classes("banner-text") }) {
            P({ classes("banner-title") }) { Text(promotion.title) }
            P({ classes("banner-period") }) { Text(formatPeriod(promotion.startsAtMillis, promotion.endsAtMillis)) }
            if (promotion.linkUrl != null) {
                Span({ classes("banner-go") }) {
                    Text(DisplayText.BANNER_GO)
                    Icon("arrow-right")
                }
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
