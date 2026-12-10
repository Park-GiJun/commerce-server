package com.gijun.commerce.catalog.shared.web.common

inline fun <T> requestValue(
    field: String,
    block: () -> T,
): T =
    try {
        block()
    } catch (e: IllegalArgumentException) {
        throw InvalidRequestException(field, e)
    }
