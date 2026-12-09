package com.gijun.commerce.catalog.shared.domain.exception

import com.gijun.commerce.kernel.exception.ConflictException
import com.gijun.commerce.kernel.exception.NotFoundException
import com.gijun.commerce.kernel.exception.UnprocessableException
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

class CategoryInactiveException(
    categoryId: String,
) : UnprocessableException(
        errorCode = CatalogErrorCode.CATEGORY_INACTIVE,
        message = "비활성 분류다: categoryId=$categoryId",
    )

class CategoryDepthExceededException(
    parentId: String,
) : UnprocessableException(
        errorCode = CatalogErrorCode.CATEGORY_DEPTH_EXCEEDED,
        message = "소분류 아래에는 분류를 만들 수 없다: parentId=$parentId",
    )

class CategoryNameDuplicatedException(
    name: String,
    cause: Throwable? = null,
) : ConflictException(
        errorCode = CatalogErrorCode.CATEGORY_NAME_DUPLICATED,
        message = "같은 상위 분류 아래에 같은 이름의 분류가 있다: name=$name",
        cause = cause,
    )
