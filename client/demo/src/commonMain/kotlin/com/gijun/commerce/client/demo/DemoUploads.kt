package com.gijun.commerce.client.demo

import com.gijun.commerce.client.core.model.ImageFile
import com.gijun.commerce.client.core.platform.KeyValueStore
import com.gijun.commerce.client.core.store.StorageKeys
import kotlin.io.encoding.Base64

internal class DemoUploads(
    private val storage: KeyValueStore,
) {
    private val files = mutableMapOf<String, ImageFile>()

    fun put(
        imageUrl: String,
        file: ImageFile,
    ) {
        files[imageUrl] = file
        storage.put(StorageKeys.DEMO_UPLOAD_PREFIX + imageUrl, Base64.encode(file.bytes))
        storage.put(StorageKeys.DEMO_UPLOADS, (stored() + imageUrl).joinToString(SEPARATOR))
    }

    fun get(imageUrl: String): ImageFile? =
        files[imageUrl] ?: read(imageUrl)?.also { files[imageUrl] = it }

    fun clear() {
        stored().forEach { storage.remove(StorageKeys.DEMO_UPLOAD_PREFIX + it) }
        storage.remove(StorageKeys.DEMO_UPLOADS)
        files.clear()
    }

    private fun stored(): List<String> = storage.get(StorageKeys.DEMO_UPLOADS)?.split(SEPARATOR)?.filter { it.isNotEmpty() }.orEmpty()

    private fun read(imageUrl: String): ImageFile? =
        storage
            .get(StorageKeys.DEMO_UPLOAD_PREFIX + imageUrl)
            ?.let { runCatching { Base64.decode(it) }.getOrNull() }
            ?.let { ImageFile(imageUrl.substringAfterLast('/'), it) }

    private companion object {
        const val SEPARATOR = "\n"
    }
}
