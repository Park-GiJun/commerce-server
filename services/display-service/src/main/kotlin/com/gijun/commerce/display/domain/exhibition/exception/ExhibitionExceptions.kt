package com.gijun.commerce.display.domain.exhibition.exception

import com.gijun.commerce.display.shared.domain.exception.DisplayErrorCode
import com.gijun.commerce.kernel.exception.ConflictException
import com.gijun.commerce.kernel.exception.NotFoundException
import com.gijun.commerce.kernel.exception.UnprocessableException

class ExhibitionNotFoundException(
    exhibitionId: String,
) : NotFoundException(
        errorCode = DisplayErrorCode.EXHIBITION_NOT_FOUND,
        message = "기획전을 찾을 수 없다: exhibitionId=$exhibitionId",
    )

class InvalidExhibitionStateException(
    exhibitionId: String,
    status: String,
) : ConflictException(
        errorCode = DisplayErrorCode.INVALID_EXHIBITION_STATE,
        message = "초안이 아닌 기획전은 공개할 수 없다: exhibitionId=$exhibitionId status=$status",
    )

class ProductNotDisplayableException(
    productIds: List<String>,
) : UnprocessableException(
        errorCode = DisplayErrorCode.PRODUCT_NOT_DISPLAYABLE,
        message = "전시할 수 없는 상품이다 (공개되지 않았거나 사본이 아직 없다): productIds=$productIds",
    )
