package com.gijun.commerce.catalog.domain.product.exception

import com.gijun.commerce.catalog.shared.domain.exception.CatalogErrorCode
import com.gijun.commerce.kernel.exception.NotFoundException

class ProductNotFoundException(
    productId: String,
) : NotFoundException(
        errorCode = CatalogErrorCode.PRODUCT_NOT_FOUND,
        message = "상품을 찾을 수 없다: productId=$productId",
    )
