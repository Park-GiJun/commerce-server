package com.gijun.commerce.inventory.domain.stockitem.exception

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.inventory.shared.domain.exception.InventoryErrorCode
import com.gijun.commerce.kernel.exception.NotFoundException
import com.gijun.commerce.kernel.exception.UnprocessableException

class ProductNotFoundException(
    productId: ProductId,
) : NotFoundException(
        errorCode = InventoryErrorCode.PRODUCT_NOT_FOUND,
        message = "상품을 찾을 수 없다: productId=$productId",
    )

class IdempotencyKeyReusedException(
    productId: ProductId,
) : UnprocessableException(
        errorCode = InventoryErrorCode.IDEMPOTENCY_KEY_REUSED,
        message = "이미 사용 된 키입니다: productId=$productId",
    )
