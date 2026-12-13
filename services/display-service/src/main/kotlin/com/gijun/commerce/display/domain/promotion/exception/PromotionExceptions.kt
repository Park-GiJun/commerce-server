package com.gijun.commerce.display.domain.promotion.exception

import com.gijun.commerce.display.shared.domain.exception.DisplayErrorCode
import com.gijun.commerce.kernel.exception.ConflictException
import com.gijun.commerce.kernel.exception.NotFoundException

class PromotionNotFoundException(
    promotionId: String,
) : NotFoundException(
        errorCode = DisplayErrorCode.PROMOTION_NOT_FOUND,
        message = "행사를 찾을 수 없다: promotionId=$promotionId",
    )

class InvalidPromotionStateException(
    promotionId: String,
    status: String,
) : ConflictException(
        errorCode = DisplayErrorCode.INVALID_PROMOTION_STATE,
        message = "초안이 아닌 행사는 공개할 수 없다: promotionId=$promotionId status=$status",
    )
