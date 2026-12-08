package com.gijun.commerce.client.core.rule

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.ImageFileType

enum class ImageFileProblem(
    val errorCode: ApiErrorCode,
) {
    EMPTY(ApiErrorCode.INVALID_REQUEST),
    TYPE(ApiErrorCode.IMAGE_TYPE_NOT_SUPPORTED),
    TOO_LARGE(ApiErrorCode.IMAGE_TOO_LARGE),
}

object ImageFileRules {
    fun problem(bytes: ByteArray): ImageFileProblem? =
        when {
            bytes.isEmpty() -> ImageFileProblem.EMPTY
            ImageFileType.of(bytes) == null -> ImageFileProblem.TYPE
            !CommerceRules.isImageFileSize(bytes.size) -> ImageFileProblem.TOO_LARGE
            else -> null
        }
}
