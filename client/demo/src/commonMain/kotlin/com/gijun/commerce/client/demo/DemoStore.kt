package com.gijun.commerce.client.demo

import com.gijun.commerce.client.core.platform.KeyValueStore
import com.gijun.commerce.client.core.store.StorageKeys
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

internal class DemoStore(
    private val storage: KeyValueStore,
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun load(): DemoState? {
        val stored = storage.get(StorageKeys.DEMO_STATE) ?: return null
        return try {
            val saved = json.parseToJsonElement(stored).jsonObject
            if (saved[VERSION_KEY] == CURRENT_VERSION) json.decodeFromJsonElement<DemoState>(saved) else null
        } catch (_: Exception) {
            null
        }
    }

    fun save(state: DemoState) {
        val saved = json.encodeToJsonElement(state).jsonObject
        storage.put(StorageKeys.DEMO_STATE, JsonObject(saved + (VERSION_KEY to CURRENT_VERSION)).toString())
    }

    private companion object {
        const val VERSION_KEY = "version"
        val CURRENT_VERSION = JsonPrimitive(DemoState.VERSION)
    }
}
