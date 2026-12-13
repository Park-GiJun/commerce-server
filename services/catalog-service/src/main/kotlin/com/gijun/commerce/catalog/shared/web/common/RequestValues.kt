package com.gijun.commerce.catalog.shared.web.common

import com.gijun.commerce.contracts.vo.UserId

const val USER_ID_HEADER = "X-User-Id"

fun actorId(userId: String): UserId = requestValue(USER_ID_HEADER) { UserId(userId) }

inline fun <T> requestValue(
    field: String,
    block: () -> T,
): T =
    try {
        block()
    } catch (e: IllegalArgumentException) {
        throw InvalidRequestException(field, e)
    }
