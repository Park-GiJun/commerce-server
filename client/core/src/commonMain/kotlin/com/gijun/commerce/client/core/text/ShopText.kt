package com.gijun.commerce.client.core.text

object ShopText {
    const val NAME = "Takt"
    const val TAGLINE = "컴퓨터 주변기기와 PC 부품을 한곳에서 고릅니다"
    const val ALL_PRODUCTS = "전체 상품"
    const val SEARCH_LABEL = "상품명 검색"
    const val SEARCH_PLACEHOLDER = "키보드, 모니터, SSD 같은 상품명으로 찾기"
    const val EMPTY_CATEGORY_TITLE = "이 분류에는 공개된 상품이 없습니다"
    const val EMPTY_CATEGORY_BODY = "다른 분류의 주변기기와 부품을 둘러보세요."
    const val EMPTY_SEARCH_TITLE = "찾는 상품이 없습니다"
    const val EMPTY_SEARCH_BODY = "검색어를 \"모니터\"처럼 짧게 줄이거나 다른 분류에서 찾아보세요."
    const val EMPTY_CART_TITLE = "장바구니가 비어 있습니다"
    const val EMPTY_CART_BODY = "키보드 · 모니터 · PC 부품을 골라 담아 보세요."
    const val EMPTY_CHECKOUT_TITLE = "주문할 상품이 없습니다"
    const val EMPTY_CHECKOUT_BODY = "장바구니에 주변기기나 부품을 담은 뒤 주문해 주세요."
    const val EMPTY_ORDERS_TITLE = "주문 내역이 없습니다"
    const val EMPTY_ORDERS_BODY = "주변기기나 부품을 골라 장바구니에 담고 주문해 보세요."
    const val FOOT_NOTE = "Takt는 포트폴리오로 만든 가게입니다. 실제 결제와 배송은 이루어지지 않습니다."

    fun pageTitle(page: String): String = "$page · $NAME"

    fun searchResult(q: String): String = "“$q” 검색 결과"
}
