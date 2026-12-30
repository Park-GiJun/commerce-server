package com.gijun.commerce.client.web.feature.support

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.text.PolicyText

@Composable
fun TermsPage() = PolicyArticle(PolicyText.TERMS, PolicyText.TERMS_LEAD, PolicyText.TERMS_SECTIONS)
