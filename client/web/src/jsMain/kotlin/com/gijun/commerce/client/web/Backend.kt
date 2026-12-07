package com.gijun.commerce.client.web

import com.gijun.commerce.client.core.api.CommerceApi
import com.gijun.commerce.client.core.api.DisplayApi
import com.gijun.commerce.client.core.api.UnconnectedDisplayApi
import com.gijun.commerce.client.core.gateway.BackendMode
import com.gijun.commerce.client.core.gateway.GatewayCommerceApi
import com.gijun.commerce.client.demo.DemoCommerceApi
import com.gijun.commerce.client.web.platform.BrowserClock
import com.gijun.commerce.client.web.platform.BrowserStorage
import com.gijun.commerce.client.web.platform.FetchTransport
import kotlinx.browser.window

object Backend {
    val mode: BackendMode = BackendMode.resolve(window.location.search, BrowserStorage)

    val DEMO_MODE: Boolean = mode == BackendMode.DEMO

    private val demo by lazy { DemoCommerceApi(BrowserStorage, BrowserClock) { Session.email } }

    val api: CommerceApi = if (DEMO_MODE) demo else GatewayCommerceApi(FetchTransport)

    val display: DisplayApi = if (DEMO_MODE) demo else UnconnectedDisplayApi

    fun resetDemo() {
        if (DEMO_MODE) demo.reset()
    }
}
