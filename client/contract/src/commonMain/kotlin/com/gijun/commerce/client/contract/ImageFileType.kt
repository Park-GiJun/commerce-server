package com.gijun.commerce.client.contract

enum class ImageFileType(
    val contentType: String,
    val extension: String,
) {
    JPEG("image/jpeg", "jpg"),
    PNG("image/png", "png"),
    WEBP("image/webp", "webp"),
    ;

    companion object {
        val ACCEPT: String = entries.joinToString(",") { it.contentType }

        private val JPEG_HEAD = listOf(0xFF, 0xD8, 0xFF)
        private val PNG_HEAD = listOf(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        private val RIFF = listOf(0x52, 0x49, 0x46, 0x46)
        private val WEBP_MARK = listOf(0x57, 0x45, 0x42, 0x50)
        private const val WEBP_MARK_OFFSET = 8
        private const val BYTE_MASK = 0xFF

        fun of(bytes: ByteArray): ImageFileType? =
            when {
                bytes.has(JPEG_HEAD, 0) -> JPEG
                bytes.has(PNG_HEAD, 0) -> PNG
                bytes.has(RIFF, 0) && bytes.has(WEBP_MARK, WEBP_MARK_OFFSET) -> WEBP
                else -> null
            }

        private fun ByteArray.has(
            signature: List<Int>,
            offset: Int,
        ): Boolean = size >= offset + signature.size && signature.indices.all { (this[offset + it].toInt() and BYTE_MASK) == signature[it] }
    }
}
