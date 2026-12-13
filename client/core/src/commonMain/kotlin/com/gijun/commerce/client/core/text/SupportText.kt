package com.gijun.commerce.client.core.text

import com.gijun.commerce.client.core.model.FaqCategory
import com.gijun.commerce.client.core.model.NoticeCategory

object SupportText {
    const val SUPPORT = "고객센터"
    const val SUPPORT_SUB = "자주 묻는 질문과 공지에서 먼저 찾아보세요."
    const val NOTICES = "공지사항"
    const val NOTICES_SUB = "가게의 운영 · 주문 · 배송 소식입니다."
    const val FAQ = "자주 묻는 질문"
    const val FAQ_SUB = "주문 · 결제 · 배송 · 취소에 대해 자주 묻는 것을 모았습니다."
    const val NAV_LABEL = "고객센터 메뉴"
    const val FOOT_LABEL = "고객 지원"

    const val LOADING_NOTICES = "공지사항을 불러오는 중"
    const val LOADING_NOTICE = "공지를 불러오는 중"
    const val LOADING_FAQ = "자주 묻는 질문을 불러오는 중"
    const val LOADING_SUPPORT = "고객센터를 불러오는 중"

    const val PINNED = "중요"
    const val NOTICES_MORE = "공지사항 전체 보기"
    const val NOTICES_BACK = "목록으로"
    const val NOTICES_EMPTY_TITLE = "공지사항이 없습니다"
    const val NOTICES_EMPTY_BODY = "새 소식이 생기면 여기에 올립니다."
    const val NOTICE_GONE_TITLE = "없는 공지입니다"
    const val NOTICE_GONE_BODY = "주소를 다시 확인하거나 공지사항 목록에서 찾아 주세요."

    const val FAQ_ALL = "전체"
    const val FAQ_CATEGORY_LABEL = "질문 분류로 좁히기"
    const val FAQ_SEARCH_LABEL = "자주 묻는 질문에서 찾기"
    const val FAQ_SEARCH_PLACEHOLDER = "배송비, 결제 시한, 취소 같은 낱말로 찾기"
    const val FAQ_SEARCH_BUTTON = "찾기"
    const val FAQ_EMPTY_TITLE = "찾는 질문이 없습니다"
    const val FAQ_EMPTY_BODY = "낱말을 \"배송\"처럼 짧게 줄이거나 다른 분류에서 찾아보세요."
    const val FAQ_TOP = "가장 많이 묻는 질문"
    const val FAQ_MORE = "자주 묻는 질문 전체 보기"

    const val SHORTCUTS = "바로 가기"
    const val SHORTCUT_ORDERS = "주문 내역 · 배송 조회"
    const val SHORTCUT_ORDERS_BODY = "주문 상태와 결제 시한, 배송이 어디까지 왔는지 봅니다."
    const val SHORTCUT_FAQ_BODY = "분류와 낱말로 답을 찾습니다."
    const val SHORTCUT_NOTICES_BODY = "가게의 새 소식을 봅니다."

    const val CONTACT = "문의 안내"
    const val CONTACT_NOTE = "Takt는 포트폴리오로 만든 가게입니다. 아래 운영 시간과 연락처는 가상의 값이고 실제로 닿지 않습니다. 문의를 받아 저장하는 기능도 아직 없습니다."
    const val CONTACT_HOURS = "운영 시간"
    const val CONTACT_HOURS_VALUE = "평일 10:00 ~ 17:00 (점심 12:00 ~ 13:00, 주말 · 공휴일 쉼)"
    const val CONTACT_EMAIL = "이메일"
    const val CONTACT_EMAIL_VALUE = "help@takt.example"
    const val CONTACT_PHONE = "전화"
    const val CONTACT_PHONE_VALUE = "전화 상담은 하지 않습니다"
    const val CONTACT_INQUIRY = "1:1 문의"
    const val CONTACT_INQUIRY_VALUE = "준비 중입니다"

    fun noticeCategory(category: NoticeCategory): String =
        when (category) {
            NoticeCategory.SERVICE -> "안내"
            NoticeCategory.ORDER -> "주문 · 결제"
            NoticeCategory.SHIPPING -> "배송"
            NoticeCategory.PRODUCT -> "상품"
        }

    fun faqCategory(category: FaqCategory): String =
        when (category) {
            FaqCategory.ORDER_PAYMENT -> "주문 · 결제"
            FaqCategory.SHIPPING -> "배송"
            FaqCategory.CANCEL_RETURN -> "취소 · 반품"
            FaqCategory.MEMBER -> "회원"
            FaqCategory.PRODUCT_WARRANTY -> "제품 · 보증"
        }

    fun faqCount(count: Int): String = "질문 ${count}개"

    fun faqFound(
        q: String,
        count: Int,
    ): String = "“$q”로 찾은 질문 ${count}개"
}
