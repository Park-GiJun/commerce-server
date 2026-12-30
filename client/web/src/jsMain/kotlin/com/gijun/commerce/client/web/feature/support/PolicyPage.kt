package com.gijun.commerce.client.web.feature.support

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.text.PolicySection
import com.gijun.commerce.client.core.text.PolicyText
import com.gijun.commerce.client.core.text.StoredItem
import com.gijun.commerce.client.web.ui.PageHeader
import org.jetbrains.compose.web.dom.Article
import org.jetbrains.compose.web.dom.Code
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

@Composable
fun TermsPage() = PolicyPage(PolicyText.TERMS, PolicyText.TERMS_LEAD, PolicyText.TERMS_SECTIONS)

@Composable
fun PrivacyPage() = PolicyPage(PolicyText.PRIVACY, PolicyText.PRIVACY_LEAD, PolicyText.PRIVACY_SECTIONS)

@Composable
private fun PolicyPage(
    title: String,
    lead: String,
    sections: List<PolicySection>,
) {
    SupportCrumbs(title)
    PageHeader(title, lead)
    Article({ classes("card", "notice-body", "policy-body") }) {
        sections.forEach { section ->
            Section({ classes("policy-section") }) {
                H2({ classes("card-title") }) { Text(section.title) }
                section.paragraphs.forEach { paragraph -> P { Text(paragraph) } }
                if (section.stored.isNotEmpty()) StoredList(section.stored)
            }
        }
    }
}

@Composable
private fun StoredList(items: List<StoredItem>) {
    Ul({ classes("policy-stored") }) {
        items.forEach { item ->
            Li {
                Code { Text(item.key) }
                P { Text(item.body) }
            }
        }
    }
}
