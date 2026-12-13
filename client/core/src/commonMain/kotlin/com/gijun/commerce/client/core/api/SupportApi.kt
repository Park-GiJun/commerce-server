package com.gijun.commerce.client.core.api

import com.gijun.commerce.client.core.model.Faq
import com.gijun.commerce.client.core.model.Notice

interface SupportApi {
    suspend fun notices(): List<Notice>

    suspend fun notice(noticeId: String): Notice?

    suspend fun faqs(): List<Faq>
}
