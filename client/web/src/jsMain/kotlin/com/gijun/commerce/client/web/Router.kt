package com.gijun.commerce.client.web

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.nav.Route
import kotlinx.browser.window

object Router {
    var route by mutableStateOf(current())
        private set

    fun start() {
        window.addEventListener("popstate", { route = current() })
    }

    fun go(url: String) {
        if (url == window.location.pathname) return
        window.history.pushState(null, "", url)
        route = current()
        window.scrollTo(0.0, 0.0)
    }

    private fun current(): Route = Route.parse(window.location.pathname)
}
