package com.gijun.commerce.client.core.gateway

data class HttpReply(
    val status: Int,
    val body: String,
)

fun interface HttpTransport {
    suspend fun get(
        path: String,
        query: List<Pair<String, String>>,
        headers: Map<String, String>,
    ): HttpReply
}
