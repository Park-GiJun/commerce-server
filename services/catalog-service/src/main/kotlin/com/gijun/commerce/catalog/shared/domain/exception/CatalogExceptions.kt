package com.gijun.commerce.catalog.shared.domain.exception

import com.gijun.commerce.kernel.exception.NotFoundException
import com.gijun.commerce.kernel.exception.ValidationException

class InvalidRequestException(
    field: String,
    cause: Throwable? = null,
) : ValidationException(
        errorCode = CatalogErrorCode.INVALID_REQUEST,
        message = "요청 값이 올바르지 않다: $field",
        cause = cause,
    )

class ProductNotFoundException(
    productId: String,
) : NotFoundException(
        errorCode = CatalogErrorCode.PRODUCT_NOT_FOUND,
        message = "상품을 찾을 수 없다: productId=$productId",
    )

class CategoryNotFoundException(
    categoryId: String,
) : NotFoundException(
        errorCode = CatalogErrorCode.CATEGORY_NOT_FOUND,
        message = "분류를 찾을 수 없다: categoryId=$categoryId",
    )
