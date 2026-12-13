package com.gijun.commerce.client.web.feature.support

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.NoticeCategory
import com.gijun.commerce.client.core.text.SupportText
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private val NoticeCategory.badge: String?
    get() =
        when (this) {
            NoticeCategory.SERVICE -> null
            NoticeCategory.ORDER -> "ds-badge-warning"
            NoticeCategory.SHIPPING -> "ds-badge-info"
            NoticeCategory.PRODUCT -> "ds-badge-success"
        }

@Composable
fun NoticeCategoryBadge(category: NoticeCategory) {
    Span({
        classes("ds-badge")
        category.badge?.let { classes(it) }
    }) { Text(SupportText.noticeCategory(category)) }
}
