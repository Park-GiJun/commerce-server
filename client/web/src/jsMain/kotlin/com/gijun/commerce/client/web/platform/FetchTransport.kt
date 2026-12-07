package com.gijun.commerce.client.web.platform

import com.gijun.commerce.client.core.gateway.HttpReply
import com.gijun.commerce.client.core.gateway.HttpTransport
import kotlinx.browser.window
import kotlinx.coroutines.await
import org.w3c.fetch.Headers
import org.w3c.fetch.RequestInit

object FetchTransport : HttpTransport {
    override suspend fun get(
        path: String,
        query: List<Pair<String, String>>,
        headers: Map<String, String>,
    ): HttpReply {
        val search = query.joinToString("&") { (key, value) -> encode(key) + "=" + encode(value) }
        val url = if (search.isEmpty()) path else "$path?$search"
        val requestHeaders = Headers().apply { headers.forEach { (name, value) -> append(name, value) } }
        val response = window.fetch(url, RequestInit(method = "GET", headers = requestHeaders)).await()
        return HttpReply(response.status.toInt(), response.text().await())
    }

    private fun encode(value: String): String = js("encodeURIComponent")(value).unsafeCast<String>()
}
