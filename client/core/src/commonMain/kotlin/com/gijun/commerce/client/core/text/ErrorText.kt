package com.gijun.commerce.client.core.text

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.api.ApiException

object ErrorText {
    const val UNKNOWN = "요청을 처리하지 못했습니다. 잠시 뒤 다시 시도해 주세요"
    const val LOAD_FAILED = "불러오지 못했습니다"
    const val RETRY = "다시 시도"

    private const val NOT_FOUND = "찾는 것이 없습니다. 지워졌거나 주소가 바뀌었을 수 있습니다"
    private const val CONFLICT = 409
    private const val UNAVAILABLE = 503
    private const val BYTES_PER_MEBIBYTE = 1_048_576

    fun of(error: Throwable): String =
        when (error) {
            is ApiException -> error.message.ifBlank { ofStatus(error.httpStatus) ?: of(error.errorCode) }
            else -> UNKNOWN
        }

    fun ofStatus(status: Int?): String? =
        when (status) {
            ApiException.UNAUTHORIZED -> "로그인이 필요합니다"
            ApiException.FORBIDDEN -> "관리자만 할 수 있습니다"
            ApiException.NOT_FOUND -> NOT_FOUND
            CONFLICT -> "지금 상태에서는 할 수 없는 일입니다. 새로 고친 뒤 다시 확인해 주세요"
            UNAVAILABLE -> "서버가 잠시 응답하지 못하고 있습니다. 잠시 뒤 다시 시도해 주세요"
            else -> null
        }

    fun of(code: ApiErrorCode?): String =
        when (code) {
            ApiErrorCode.INVALID_REQUEST -> "입력한 값의 형식이 올바르지 않습니다"
            ApiErrorCode.LOGIN_FAILED -> "이메일 또는 비밀번호가 맞지 않습니다"
            ApiErrorCode.USER_NOT_FOUND -> "회원 정보를 찾을 수 없습니다. 다시 로그인해 주세요"
            ApiErrorCode.EMAIL_DUPLICATED -> "이미 가입한 이메일입니다"
            ApiErrorCode.PRODUCT_NOT_FOUND -> "상품을 찾을 수 없습니다"
            ApiErrorCode.CATEGORY_NOT_FOUND -> "분류를 찾을 수 없습니다"
            ApiErrorCode.ORDER_NOT_FOUND -> "주문을 찾을 수 없습니다"
            ApiErrorCode.SHIPMENT_NOT_FOUND -> "배송을 찾을 수 없습니다"
            ApiErrorCode.INVALID_ORDER_STATE -> "지금 상태의 주문에는 할 수 없는 일입니다"
            ApiErrorCode.INVALID_SHIPMENT_STATE -> "지금 상태의 배송에는 할 수 없는 일입니다"
            ApiErrorCode.PAYMENT_NOT_ALLOWED -> "결제할 수 없는 주문입니다. 결제 시한이 지났거나 이미 끝난 주문입니다"
            ApiErrorCode.CATEGORY_NAME_DUPLICATED -> "같은 상위 분류 아래에 같은 이름의 분류가 있습니다"
            ApiErrorCode.CATEGORY_HAS_ACTIVE_CHILDREN -> "아래에 활성 분류가 남아 있어 비활성화할 수 없습니다"
            ApiErrorCode.CART_EMPTY -> "장바구니가 비어 있습니다"
            ApiErrorCode.CART_LINE_LIMIT -> "장바구니에는 상품을 ${CommerceRules.CART_LINE_LIMIT}가지까지 담을 수 있습니다"
            ApiErrorCode.IDEMPOTENCY_KEY_REUSED -> "같은 요청을 다른 내용으로 다시 보냈습니다"
            ApiErrorCode.PRODUCT_NOT_ORDERABLE -> "지금은 주문할 수 없는 상품이 있습니다"
            ApiErrorCode.CATEGORY_NOT_LEAF -> "상품은 소분류에만 등록할 수 있습니다"
            ApiErrorCode.CATEGORY_INACTIVE -> "비활성 분류입니다"
            ApiErrorCode.CATEGORY_DEPTH_EXCEEDED -> "소분류 아래에는 분류를 만들 수 없습니다"
            ApiErrorCode.CART_UNAVAILABLE -> "장바구니를 읽지 못했습니다. 잠시 뒤 다시 주문해 주세요"
            ApiErrorCode.IMAGE_TYPE_NOT_SUPPORTED -> "JPEG · PNG · WebP 그림만 올릴 수 있습니다"
            ApiErrorCode.IMAGE_TOO_LARGE -> "그림은 ${CommerceRules.IMAGE_FILE_MAX_BYTES / BYTES_PER_MEBIBYTE}MiB까지 올릴 수 있습니다"
            ApiErrorCode.IMAGE_STORAGE_UNAVAILABLE -> "그림을 저장하지 못했습니다. 잠시 뒤 다시 올려 주세요"
            ApiErrorCode.PROMOTION_NOT_FOUND -> "이벤트를 찾을 수 없습니다"
            ApiErrorCode.EXHIBITION_NOT_FOUND -> "기획전을 찾을 수 없습니다"
            ApiErrorCode.INVALID_PROMOTION_STATE -> "초안 상태의 이벤트만 공개할 수 있습니다"
            ApiErrorCode.INVALID_EXHIBITION_STATE -> "초안 상태의 기획전만 공개할 수 있습니다"
            ApiErrorCode.DISPLAY_PERIOD_ENDED -> "끝 시각이 이미 지나 공개할 수 없습니다. 기간을 바꿔 새로 만들어 주세요"
            ApiErrorCode.PRODUCT_NOT_DISPLAYABLE -> "공개되지 않은 상품이 들어 있어 기획전에 넣을 수 없습니다"
            ApiErrorCode.NOT_FOUND -> NOT_FOUND
            ApiErrorCode.BAD_REQUEST,
            ApiErrorCode.METHOD_NOT_ALLOWED,
            ApiErrorCode.INTERNAL_ERROR,
            null,
            -> UNKNOWN
        }
}
