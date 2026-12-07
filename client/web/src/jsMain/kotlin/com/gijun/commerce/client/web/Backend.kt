package com.gijun.commerce.client.web

import com.gijun.commerce.client.core.api.CommerceApi
import com.gijun.commerce.client.demo.DemoCommerceApi
import com.gijun.commerce.client.web.platform.BrowserClock
import com.gijun.commerce.client.web.platform.BrowserStorage

object Backend {
    const val DEMO_MODE = true

    private val demo = DemoCommerceApi(BrowserStorage, BrowserClock) { Session.email }

    val api: CommerceApi = demo

    fun resetDemo() = demo.reset()
}
