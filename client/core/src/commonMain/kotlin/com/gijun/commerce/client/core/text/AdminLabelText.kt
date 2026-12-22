package com.gijun.commerce.client.core.text

import com.gijun.commerce.client.core.format.Format

object AdminLabelText {
    private const val LEAF_DEPTH = 3

    const val MENU = "관리자 메뉴"

    fun pageTitle(section: String): String = "관리자 · $section"

    const val COLUMN_ACTION = "할 일"
    const val COLUMN_STATUS = "상태"
    const val COLUMN_NAME = "이름"
    const val COLUMN_PRODUCT_ID = "상품 ID"
    const val COLUMN_IMAGE = "그림"
    const val COLUMN_CATEGORY = "분류"
    const val COLUMN_AVAILABLE = "가용"
    const val COLUMN_RESERVED = "예약"
    const val COLUMN_TOTAL = "합계"
    const val COLUMN_SHIPMENT_CREATED = "배송 생성"
    const val COLUMN_PERIOD = "기간"
    const val COLUMN_ORDER = "순서"
    const val COLUMN_VISIBLE = "메인 노출"
    const val COLUMN_PRODUCT_COUNT = "상품 수"
    const val SHOW = "보기"

    const val PRODUCT = "상품"
    const val PRICE_WON = "가격(원)"
    const val ORDER_ID = "주문 번호"
    const val RECIPIENT_NAME = "받는 사람"
    const val RECIPIENT_PHONE = "연락처"
    const val ADDRESS = "주소"
    const val TRACKING_NO = "송장 번호"
    const val PLACEMENT = "자리"
    const val TITLE = "제목"
    const val LINK_URL = "연결 주소"
    const val LINK_URL_OPTIONAL = "연결 주소 (선택)"

    const val PRODUCT_LIST = "상품 목록"
    const val STOCK_LIST = "재고 목록"
    const val SHIPMENT_LIST = "배송 목록"
    const val PROMOTION_LIST = "이벤트 목록"
    const val EXHIBITION_LIST = "기획전 목록"

    const val PRODUCT_FILTER = "상품 상태로 좁히기"
    const val SHIPMENT_FILTER = "배송 상태로 좁히기"
    const val PROMOTION_FILTER = "이벤트 상태로 좁히기"
    const val EXHIBITION_FILTER = "기획전 상태로 좁히기"

    const val LOADING_STOCKS = "재고를 불러오는 중"
    const val LOADING_SHIPMENTS = "배송을 불러오는 중"

    const val CATEGORY_CREATE_TITLE = "분류 만들기"
    const val CATEGORY_RENAME_TITLE = "분류 이름 변경"
    const val PRODUCT_REGISTER_TITLE = "상품 등록"
    const val PROMOTION_CREATE_TITLE = "이벤트 만들기"
    const val EXHIBITION_CREATE_TITLE = "기획전 만들기"

    const val PARENT_CATEGORY = "상위 분류"
    const val CATEGORY_NAME = "분류 이름"
    const val RENAME_SUBMIT = "이름 바꾸기"

    fun createsDepth(depth: String): String = "${depth}을(를) 만듭니다"

    fun createDepth(depth: String): String = "$depth 만들기"

    fun newNameOf(
        categoryId: String,
        depth: String,
    ): String = "$categoryId · ${depth}의 새 이름"

    const val AVAILABLE_STOCK = "가용 재고"
    const val RESERVED_STOCK = "예약 재고"
    const val RECEIPT_QUANTITY = "입고 수량"
    const val RECEIPT_HINT = "입고하면 가용 재고가 그만큼 늘어납니다"

    fun count(quantity: Long): String = Format.number(quantity) + "개"

    val leaf: String = AdminText.depth(LEAF_DEPTH)
    const val PICK_LEAF = "소분류를 골라 주세요"
    const val PRODUCT_NAME = "상품 이름"
    const val DESCRIPTION = "설명"
    const val DESCRIPTION_OPTIONAL = "설명 (선택)"
    const val IMAGE_FILE_OPTIONAL = "대표 이미지 올리기 (선택)"
    const val IMAGE_REMOVE = "그림 빼기"
    const val PRODUCT_IMAGE_URL_OPTIONAL = "대표 이미지 주소 (선택)"
    const val PRODUCT_IMAGE_URL_HINT = "파일을 올리면 채워집니다. 밖의 주소를 직접 넣어도 되고, 비워 두면 자리 그림이 나옵니다."
    const val PRODUCT_REGISTER_SUBMIT = "공개 전 상태로 등록"

    const val IMAGE_URL = "이미지 주소"
    const val IMAGE_URL_OPTIONAL = "이미지 주소 (선택)"
    const val STARTS_AT = "시작 시각"
    const val ENDS_AT = "끝 시각"
    const val DISPLAY_ORDER_OPTIONAL = "노출 순서 (선택)"
    const val DRAFT_SUBMIT = "초안으로 만들기"
    const val ADD_PRODUCT = "상품 넣기"

    fun moveUp(name: String): String = "$name 앞으로"

    fun moveDown(name: String): String = "$name 뒤로"

    fun remove(name: String): String = "$name 빼기"

    fun productsOf(
        title: String,
        productCount: String,
    ): String = "\"$title\"의 $productCount"
}
