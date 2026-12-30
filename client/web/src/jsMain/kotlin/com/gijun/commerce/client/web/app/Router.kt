package com.gijun.commerce.client.web.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.nav.LoginReturn
import com.gijun.commerce.client.core.nav.Route
import kotlinx.browser.window

object Router {
    var route by mutableStateOf(current())
        private set

    var search by mutableStateOf(window.location.search)
        private set

    fun start() {
        ScrollRestore.start()
        window.addEventListener("popstate", {
            sync()
            ScrollRestore.arrive()
        })
    }

    fun go(url: String) {
        if (url == here()) return
        ScrollRestore.leave()
        window.history.pushState(null, "", url)
        sync()
        window.scrollTo(0.0, 0.0)
    }

    fun replace(url: String) {
        ScrollRestore.forget()
        window.history.replaceState(null, "", url)
        sync()
        window.scrollTo(0.0, 0.0)
    }

    fun goLogin() {
        if (route == Route.Login) return
        if (route == Route.Signup) return switchToLogin()
        val url = LoginReturn.loginUrl(here())
        if (route.requiresLogin && !Session.isSignedIn) replace(url) else go(url)
    }

    fun leaveLogin() {
        replace(LoginReturn.next(search))
    }

    fun signOut() {
        Session.signOut()
        go(Route.MAIN_URL)
    }

    fun switchToLogin() {
        replace(LoginReturn.loginUrlKeeping(search))
    }

    private fun here(): String = window.location.pathname + window.location.search

    private fun sync() {
        route = current()
        search = window.location.search
    }

    private fun current(): Route = Route.parse(window.location.pathname)
}
