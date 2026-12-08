package com.gijun.commerce.client.core.model

class ImageFile(
    val name: String,
    val bytes: ByteArray,
)

data class UploadedImage(
    val imageUrl: String,
    val contentType: String,
    val size: Long,
)
