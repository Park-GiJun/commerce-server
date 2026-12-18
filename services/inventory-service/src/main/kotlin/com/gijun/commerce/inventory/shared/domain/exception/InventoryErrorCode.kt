package com.gijun.commerce.inventory.shared.domain.exception

import com.gijun.commerce.kernel.exception.ErrorCode

enum class InventoryErrorCode : ErrorCode {
    INVALID_REQUEST,
    PRODUCT_NOT_FOUND,
    IDEMPOTENCY_KEY_REUSED,
    ;

    override val code: String get() = name
}
