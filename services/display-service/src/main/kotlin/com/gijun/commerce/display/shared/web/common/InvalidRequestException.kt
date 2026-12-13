package com.gijun.commerce.display.shared.web.common

import com.gijun.commerce.display.shared.domain.exception.DisplayErrorCode
import com.gijun.commerce.kernel.exception.ValidationException

class InvalidRequestException(
    field: String,
    cause: Throwable? = null,
) : ValidationException(
        errorCode = DisplayErrorCode.INVALID_REQUEST,
        message = "요청 값이 올바르지 않다: $field",
        cause = cause,
    )
