package com.gijun.commerce.catalog.shared.web.common

import com.gijun.commerce.catalog.shared.domain.exception.CatalogErrorCode
import com.gijun.commerce.kernel.exception.ValidationException

class InvalidRequestException(
    field: String,
    cause: Throwable? = null,
) : ValidationException(
        errorCode = CatalogErrorCode.INVALID_REQUEST,
        message = "요청 값이 올바르지 않다: $field",
        cause = cause,
    )
