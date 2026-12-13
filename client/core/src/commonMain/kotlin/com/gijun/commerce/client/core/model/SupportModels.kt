package com.gijun.commerce.client.core.model

enum class NoticeCategory {
    SERVICE,
    ORDER,
    SHIPPING,
    PRODUCT,
}

data class Notice(
    val noticeId: String,
    val category: NoticeCategory,
    val title: String,
    val paragraphs: List<String>,
    val postedAtMillis: Long,
    val pinned: Boolean = false,
)

enum class FaqCategory {
    ORDER_PAYMENT,
    SHIPPING,
    CANCEL_RETURN,
    MEMBER,
    PRODUCT_WARRANTY,
    ;

    companion object {
        fun of(name: String?): FaqCategory? = entries.firstOrNull { it.name == name }
    }
}

data class Faq(
    val faqId: String,
    val category: FaqCategory,
    val question: String,
    val paragraphs: List<String>,
)
