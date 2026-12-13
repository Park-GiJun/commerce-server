package com.gijun.commerce.client.demo

import com.gijun.commerce.client.core.api.SupportApi
import com.gijun.commerce.client.core.model.Faq
import com.gijun.commerce.client.core.model.Notice
import com.gijun.commerce.client.core.rule.SupportRules

object DemoSupportApi : SupportApi {
    override suspend fun notices(): List<Notice> = SupportRules.ordered(DemoSupportSeed.NOTICES)

    override suspend fun notice(noticeId: String): Notice? = DemoSupportSeed.NOTICES.firstOrNull { it.noticeId == noticeId }

    override suspend fun faqs(): List<Faq> = DemoSupportSeed.FAQS
}
