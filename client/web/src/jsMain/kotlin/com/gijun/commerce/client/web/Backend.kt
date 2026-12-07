package com.gijun.commerce.client.web

import com.gijun.commerce.client.core.api.CommerceApi
import com.gijun.commerce.client.demo.DemoCommerceApi

object Backend {
    const val DEMO_MODE = true

    val api: CommerceApi = DemoCommerceApi()
}
