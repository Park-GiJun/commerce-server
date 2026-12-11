package com.gijun.commerce.catalog.shared.domain.exception

import com.gijun.commerce.kernel.exception.ErrorCode

enum class CatalogErrorCode : ErrorCode {
    INVALID_REQUEST,
    PRODUCT_NOT_FOUND,
    CATEGORY_NOT_FOUND,
    CATEGORY_INACTIVE,
    CATEGORY_NOT_LEAF,
    CATEGORY_DEPTH_EXCEEDED,
    CATEGORY_NAME_DUPLICATED,
    CATEGORY_HAS_ACTIVE_CHILDREN,
    ;

    override val code: String get() = name
}
