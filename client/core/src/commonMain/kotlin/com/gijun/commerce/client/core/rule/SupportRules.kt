package com.gijun.commerce.client.core.rule

import com.gijun.commerce.client.core.model.Faq
import com.gijun.commerce.client.core.model.FaqCategory
import com.gijun.commerce.client.core.model.Notice

object SupportRules {
    const val HUB_FAQ_COUNT = 5
    const val HUB_NOTICE_COUNT = 4
    const val FAQ_QUERY_MAX_LENGTH = 50

    private val NOTICE_ID = Regex("^N[0-9]{4,9}$")
    private val BLANKS = Regex("\\s+")

    fun isNoticeId(value: String): Boolean = NOTICE_ID.matches(value)

    fun ordered(notices: List<Notice>): List<Notice> =
        notices.sortedWith(
            compareByDescending<Notice> { it.pinned }
                .thenByDescending { it.postedAtMillis }
                .thenByDescending { it.noticeId },
        )

    fun latest(
        notices: List<Notice>,
        count: Int = HUB_NOTICE_COUNT,
    ): List<Notice> = ordered(notices).take(count)

    fun top(
        faqs: List<Faq>,
        count: Int = HUB_FAQ_COUNT,
    ): List<Faq> = faqs.take(count)

    fun normalizeQuery(q: String?): String? =
        q
            ?.trim()
            ?.take(FAQ_QUERY_MAX_LENGTH)
            ?.trim()
            ?.ifEmpty { null }

    fun find(
        faqs: List<Faq>,
        category: FaqCategory?,
        q: String?,
    ): List<Faq> {
        val words =
            normalizeQuery(q)
                ?.lowercase()
                ?.split(BLANKS)
                .orEmpty()
        return faqs.filter { faq ->
            (category == null || faq.category == category) &&
                words.all { word -> faq.question.lowercase().contains(word) || faq.paragraphs.any { it.lowercase().contains(word) } }
        }
    }
}
