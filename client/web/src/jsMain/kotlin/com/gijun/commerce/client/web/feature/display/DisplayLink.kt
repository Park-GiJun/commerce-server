package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.web.ui.AppLink
import org.jetbrains.compose.web.dom.A
import org.jetbrains.compose.web.dom.Div

private const val INTERNAL_PREFIX = "/"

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
