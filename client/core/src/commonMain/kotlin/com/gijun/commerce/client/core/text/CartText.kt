package com.gijun.commerce.client.core.text

object CartText {
    const val TITLE = "장바구니"
    const val LOADING = "장바구니를 불러오는 중"
    const val LINES_TITLE = "담은 상품"
    const val ORDER = "주문하기"
    const val KEEP_SHOPPING = "쇼핑 계속하기"
    const val VIEW = "장바구니 보기"
    const val BACK = "장바구니로 돌아가기"
    const val UNDO = "되돌리기"
    const val RESTORED = "장바구니에 다시 담았습니다"

    fun quantityLabel(productName: String): String = "$productName 수량"

    fun removeLabel(productName: String): String = "$productName 빼기"
}
