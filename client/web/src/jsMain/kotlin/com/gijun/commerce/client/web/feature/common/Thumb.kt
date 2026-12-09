package com.gijun.commerce.client.web.feature.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.ui.Icon
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Img

@Composable
fun Thumb(
    imageUrl: String?,
    vararg classNames: String,
) {
    var failed by remember(imageUrl) { mutableStateOf(false) }
    Div({ classes("thumb", *classNames) }) {
        if (imageUrl == null || failed) {
            Icon("image", "thumb-empty")
        } else {
            Img(src = Backend.imageSrc(imageUrl), alt = "") {
                attr("loading", "lazy")
                attr("decoding", "async")
                addEventListener("error") { failed = true }
            }
        }
    }
}
