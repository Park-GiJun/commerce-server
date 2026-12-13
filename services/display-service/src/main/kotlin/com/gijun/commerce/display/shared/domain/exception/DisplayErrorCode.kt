package com.gijun.commerce.display.shared.domain.exception

import com.gijun.commerce.kernel.exception.ErrorCode

enum class DisplayErrorCode : ErrorCode {
    INVALID_REQUEST,
    PROMOTION_NOT_FOUND,
    EXHIBITION_NOT_FOUND,
    INVALID_PROMOTION_STATE,
    INVALID_EXHIBITION_STATE,
    DISPLAY_PERIOD_ENDED,
    PRODUCT_NOT_DISPLAYABLE,
    ;

    override val code: String get() = name
}
