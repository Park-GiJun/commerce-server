package com.gijun.commerce.client.core.text

object ShopText {
    const val NAME = "Takt"
    const val TAGLINE = "키보드 · 마우스 · 헤드셋, 게이밍 주변기기 브랜드"
    const val ALL_PRODUCTS = "전체 상품"
    const val CATEGORY_PRODUCTS = "분류의 상품"
    const val SEARCH_LABEL = "상품명 검색"
    const val SEARCH_PLACEHOLDER = "Kadenz, 마우스, 헤드셋 같은 상품명으로 찾기"
    const val EMPTY_CATEGORY_TITLE = "이 분류에는 공개된 상품이 없습니다"
    const val EMPTY_CATEGORY_BODY = "다른 분류의 Takt 제품을 둘러보세요."
    const val EMPTY_SEARCH_TITLE = "찾는 상품이 없습니다"
    const val EMPTY_SEARCH_BODY = "검색어를 \"Kadenz\"처럼 상품 이름의 한 낱말로 줄이거나 분류에서 찾아보세요."
    const val CLEAR_SEARCH = "검색어 지우기"
    const val LOADING_PRODUCTS = "상품을 불러오는 중"
    const val PRODUCT = "상품"
    const val LOADING_PRODUCT = "상품을 불러오는 중"
    const val PRODUCT_GONE_TITLE = "지금은 볼 수 없는 상품입니다"
    const val PRODUCT_GONE_BODY = "주소가 틀렸거나 공개되지 않은 상품입니다. 전체 상품에서 다시 찾아 주세요."
    const val SIGN_IN_TO_ADD = "담으려면 로그인이 필요합니다."
    const val EMPTY_CART_TITLE = "장바구니가 비어 있습니다"
    const val EMPTY_CART_BODY = "키보드 · 마우스 · 헤드셋을 골라 담아 보세요."
    const val EMPTY_CHECKOUT_TITLE = "주문할 상품이 없습니다"
    const val EMPTY_CHECKOUT_BODY = "장바구니에 상품을 담은 뒤 주문해 주세요."
    const val EMPTY_ORDERS_TITLE = "주문 내역이 없습니다"
    const val EMPTY_ORDERS_BODY = "마음에 드는 장비를 골라 장바구니에 담고 주문해 보세요."
    const val FOOT_NOTE = "Takt는 포트폴리오로 만든 가게입니다. 실제 결제와 배송은 이루어지지 않습니다."

    fun pageTitle(page: String): String = "$page · $NAME"

    fun searchChip(q: String): String = "검색어: $q"

    fun allSeen(count: Int): String = "상품 ${count}개를 모두 봤습니다"

    fun productNumber(productId: String): String = "상품 번호 $productId"
}
