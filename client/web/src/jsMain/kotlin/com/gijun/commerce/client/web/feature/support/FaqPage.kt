package com.gijun.commerce.client.web.feature.support

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.FaqCategory
import com.gijun.commerce.client.core.nav.FaqParams
import com.gijun.commerce.client.core.rule.SupportRules
import com.gijun.commerce.client.core.text.SupportText
import com.gijun.commerce.client.core.text.UiText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.ChipLink
import com.gijun.commerce.client.web.ui.FilterChips
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.rememberLoad
import com.gijun.commerce.client.web.ui.rememberRetry
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

@Composable
fun FaqPage() {
    val params = FaqParams.parse(Router.search)
    val retry = rememberRetry()
    val load = rememberLoad(retry.turn) { Backend.support.faqs() }
    SupportCrumbs(SupportText.FAQ)
    PageHeader(SupportText.FAQ, SupportText.FAQ_SUB)
    FaqSearch(params)
    FilterChips(
        SupportText.FAQ_CATEGORY_LABEL,
        listOf(ChipLink(UiText.ALL, params.copy(category = null).toUrl(), params.category == null)) +
            FaqCategory.entries.map { category ->
                ChipLink(SupportText.faqCategory(category), params.copy(category = category).toUrl(), params.category == category)
            },
    )
    LoadView(load, SupportText.LOADING_FAQ, retry::again) { faqs ->
        val found = SupportRules.find(faqs, params.category, params.q)
        val q = params.q
        P({
            classes("faq-count")
            attr("role", "status")
        }) { Text(if (q == null) SupportText.faqCount(found.size) else SupportText.faqFound(q, found.size)) }
        Card(null, "faq-card") {
            if (found.isEmpty()) {
                StateBlock("search", SupportText.FAQ_EMPTY_TITLE, SupportText.FAQ_EMPTY_BODY)
            } else {
                FaqList(found, showCategory = params.category == null)
            }
        }
    }
}
