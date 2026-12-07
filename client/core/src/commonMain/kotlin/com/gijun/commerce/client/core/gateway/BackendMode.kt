package com.gijun.commerce.client.core.gateway

import com.gijun.commerce.client.core.platform.KeyValueStore
import com.gijun.commerce.client.core.store.StorageKeys

enum class BackendMode(
    val wire: String,
) {
    DEMO("demo"),
    GATEWAY("gateway"),
    ;

    companion object {
        const val QUERY_KEY = "backend"
        val DEFAULT = DEMO

        fun of(wire: String?): BackendMode? = entries.firstOrNull { it.wire == wire }

        fun requested(search: String): BackendMode? =
            search
                .removePrefix("?")
                .split('&')
                .firstOrNull { it.substringBefore('=') == QUERY_KEY }
                ?.let { of(it.substringAfter('=', "")) }

        fun resolve(
            search: String,
            storage: KeyValueStore,
        ): BackendMode {
            val asked = requested(search)
            if (asked != null) storage.put(StorageKeys.BACKEND, asked.wire)
            return asked ?: of(storage.get(StorageKeys.BACKEND)) ?: DEFAULT
        }
    }
}
