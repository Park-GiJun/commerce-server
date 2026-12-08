package com.gijun.commerce.client.web.platform

import com.gijun.commerce.client.core.model.ImageFile
import kotlin.js.Promise
import kotlinx.coroutines.await
import org.khronos.webgl.ArrayBuffer
import org.khronos.webgl.Int8Array
import org.w3c.dom.url.URL
import org.w3c.files.Blob
import org.w3c.files.BlobPropertyBag
import org.w3c.files.File

object ImageFiles {
    suspend fun read(file: File): ImageFile {
        val buffer = file.asDynamic().arrayBuffer().unsafeCast<Promise<ArrayBuffer>>().await()
        return ImageFile(file.name, Int8Array(buffer).unsafeCast<ByteArray>())
    }

    fun objectUrl(
        file: ImageFile,
        contentType: String,
    ): String = URL.createObjectURL(Blob(arrayOf(file.bytes), BlobPropertyBag(type = contentType)))

    fun release(objectUrl: String) {
        URL.revokeObjectURL(objectUrl)
    }
}
