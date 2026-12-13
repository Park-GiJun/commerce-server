package com.gijun.commerce.client.core.gateway

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.ApiHeaders
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.text.GatewayText
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Instant

internal class GatewayReader(
    private val transport: HttpTransport,
) {
    suspend fun read(
        path: String,
        query: List<Pair<String, String>> = emptyList(),
    ): Any? {
        val reply =
            try {
                transport.get(path, query, HEADERS)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                throw ApiException(GatewayCommerceApi.UNREACHABLE, GatewayText.UNREACHABLE)
            }
        val envelope =
            try {
                JsonReader.parse(reply.body) as? Map<*, *>
            } catch (_: JsonFormatException) {
                null
            }
        if (reply.status !in SUCCESS) throw failure(reply.status, envelope)
        return envelope?.get("data") ?: throw broken()
    }

    private fun failure(
        status: Int,
        envelope: Map<*, *>?,
    ): ApiException {
        val code = (envelope?.get("error") as? Map<*, *>)?.get("code") as? String
        return if (code != null && ApiErrorCode.of(code) != null) ApiException(code, "") else ApiException.ofStatus(status)
    }

    fun obj(node: Any?): Map<*, *> = node as? Map<*, *> ?: throw broken()

    fun list(node: Any?): List<*> = node as? List<*> ?: throw broken()

    fun text(
        fields: Map<*, *>,
        key: String,
    ): String = fields[key] as? String ?: throw broken()

    fun long(
        fields: Map<*, *>,
        key: String,
    ): Long = fields[key] as? Long ?: throw broken()

    fun millis(
        fields: Map<*, *>,
        key: String,
    ): Long =
        try {
            Instant.parse(text(fields, key)).toEpochMilliseconds()
        } catch (_: IllegalArgumentException) {
            throw broken()
        }

    private fun broken() = ApiException(GatewayCommerceApi.BROKEN_REPLY, GatewayText.BROKEN_REPLY)

    private companion object {
        val SUCCESS = 200..299
        val HEADERS = mapOf(ApiHeaders.API_VERSION to ApiHeaders.API_VERSION_DEFAULT, "Accept" to "application/json")
    }
}
