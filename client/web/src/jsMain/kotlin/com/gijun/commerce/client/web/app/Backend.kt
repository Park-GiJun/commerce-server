package com.gijun.commerce.client.web.app

import com.gijun.commerce.client.contract.ImageFileType
import com.gijun.commerce.client.core.api.CommerceApi
import com.gijun.commerce.client.core.api.DisplayApi
import com.gijun.commerce.client.core.api.SupportApi
import com.gijun.commerce.client.core.api.UnconnectedDisplayApi
import com.gijun.commerce.client.core.gateway.BackendMode
import com.gijun.commerce.client.core.gateway.GatewayCommerceApi
import com.gijun.commerce.client.core.gateway.GatewayDisplayApi
import com.gijun.commerce.client.core.gateway.MixedCommerceApi
import com.gijun.commerce.client.core.gateway.MixedDisplayApi
import com.gijun.commerce.client.demo.DemoCommerceApi
import com.gijun.commerce.client.demo.DemoSupportApi
import com.gijun.commerce.client.web.platform.BrowserClock
import com.gijun.commerce.client.web.platform.BrowserStorage
import com.gijun.commerce.client.web.platform.FetchTransport
import com.gijun.commerce.client.web.platform.ImageFiles
import kotlinx.browser.document
import kotlinx.browser.window

object Backend {
    private const val DEFAULT_MODE_META = "meta[name=commerce-backend]"

    private val defaultMode: BackendMode =
        BackendMode.of(document.querySelector(DEFAULT_MODE_META)?.getAttribute("content")) ?: BackendMode.DEFAULT

    val mode: BackendMode = BackendMode.resolve(window.location.search, BrowserStorage, defaultMode)

    val DEMO_MODE: Boolean = mode != BackendMode.GATEWAY

    private val demo by lazy { DemoCommerceApi(BrowserStorage, BrowserClock) { Session.email } }

    val api: CommerceApi =
        when (mode) {
            BackendMode.DEMO -> demo
            BackendMode.GATEWAY -> GatewayCommerceApi(FetchTransport)
            BackendMode.MIXED -> MixedCommerceApi(GatewayCommerceApi(FetchTransport), demo)
        }

    val DISPLAY_ADMIN: Boolean = mode == BackendMode.DEMO

    val display: DisplayApi =
        when (mode) {
            BackendMode.DEMO -> demo
            BackendMode.GATEWAY -> UnconnectedDisplayApi
            BackendMode.MIXED -> MixedDisplayApi(GatewayDisplayApi(FetchTransport), demo)
        }

    val support: SupportApi = DemoSupportApi

    private val objectUrls = mutableMapOf<String, String>()

    fun imageSrc(imageUrl: String): String {
        if (!DEMO_MODE) return imageUrl
        objectUrls[imageUrl]?.let { return it }
        val file = demo.uploadedImage(imageUrl) ?: return imageUrl
        val type = ImageFileType.of(file.bytes) ?: return imageUrl
        return ImageFiles.objectUrl(file, type.contentType).also { objectUrls[imageUrl] = it }
    }

    fun resetDemo() {
        if (!DEMO_MODE) return
        objectUrls.values.forEach { ImageFiles.release(it) }
        objectUrls.clear()
        demo.reset()
    }
}
