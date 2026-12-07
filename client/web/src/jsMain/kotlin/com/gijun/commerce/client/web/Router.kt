package com.gijun.commerce.client.web

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.nav.Route
import kotlinx.browser.window

object Router {
    var route by mutableStateOf(current())
        private set

    var search by mutableStateOf(window.location.search)
        private set

    private var afterLogin: String? = null

    fun start() {
        window.addEventListener("popstate", { sync() })
    }

    fun go(url: String) {
        if (url == here()) return
        window.history.pushState(null, "", url)
        sync()
        window.scrollTo(0.0, 0.0)
    }

    fun replace(url: String) {
        window.history.replaceState(null, "", url)
        sync()
        window.scrollTo(0.0, 0.0)
    }

    fun goLogin() {
        if (window.location.pathname != Route.LOGIN_URL) afterLogin = here()
        go(Route.LOGIN_URL)
    }

    fun leaveLogin() {
        val next = afterLogin ?: Route.PRODUCTS_URL
        afterLogin = null
        go(next)
    }

    private fun here(): String = window.location.pathname + window.location.search

    private fun sync() {
        route = current()
        search = window.location.search
    }

    private fun current(): Route = Route.parse(window.location.pathname)
}
