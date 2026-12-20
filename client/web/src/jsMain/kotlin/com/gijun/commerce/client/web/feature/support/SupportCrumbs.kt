package com.gijun.commerce.client.web.feature.support

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.SupportText
import com.gijun.commerce.client.web.feature.common.Breadcrumb
import com.gijun.commerce.client.web.feature.common.Crumb

@Composable
fun SupportCrumbs(
    last: String? = null,
    lastUrl: String? = null,
) {
    Breadcrumb(
        if (last == null) {
            listOf(Crumb(SupportText.SUPPORT))
        } else {
            listOf(Crumb(SupportText.SUPPORT, Route.SUPPORT_URL), Crumb(last, lastUrl))
        },
    )
}
