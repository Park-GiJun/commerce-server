package com.gijun.commerce.client.demo

import com.gijun.commerce.client.core.platform.KeyValueStore
import com.gijun.commerce.client.core.store.StorageKeys
import kotlinx.serialization.json.Json

internal class DemoStore(
    private val storage: KeyValueStore,
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun load(): DemoState? {
        val stored = storage.get(StorageKeys.DEMO_STATE) ?: return null
        return try {
            json.decodeFromString<DemoState>(stored).takeIf { it.version == DemoState.VERSION }
        } catch (_: Exception) {
            null
        }
    }

    fun save(state: DemoState) {
        storage.put(StorageKeys.DEMO_STATE, json.encodeToString(state))
    }
}
