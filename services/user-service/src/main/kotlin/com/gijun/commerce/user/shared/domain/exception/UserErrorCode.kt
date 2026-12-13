package com.gijun.commerce.user.shared.domain.exception

import com.gijun.commerce.kernel.exception.ErrorCode

enum class UserErrorCode : ErrorCode {
    INVALID_REQUEST,
    EMAIL_DUPLICATED,
    LOGIN_FAILED,
    ;

    override val code: String get() = name
}
