package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.web.app.Router
import org.jetbrains.compose.web.dom.A

@Composable
fun AppLink(
    url: String,
    vararg classNames: String,
    current: Boolean = false,
    id: String? = null,
    content: @Composable () -> Unit,
) {
    A(href = url, attrs = {
        classes(*classNames)
        if (id != null) id(id)
        if (current) attr("aria-current", "page")
        onClick { event ->
            if (event.ctrlKey || event.metaKey || event.shiftKey || event.button.toInt() != 0) return@onClick
            event.preventDefault()
            Router.go(url)
        }
    }) { content() }
}
