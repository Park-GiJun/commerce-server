package com.gijun.commerce.catalog.shared.web.common

import com.gijun.commerce.catalog.shared.domain.exception.InvalidRequestException

inline fun <T> requestValue(
    field: String,
    block: () -> T,
): T =
    try {
        block()
    } catch (e: IllegalArgumentException) {
        throw InvalidRequestException(field, e)
    }
