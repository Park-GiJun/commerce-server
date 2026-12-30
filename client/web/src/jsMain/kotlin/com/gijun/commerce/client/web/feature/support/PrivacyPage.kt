package com.gijun.commerce.client.web.feature.support

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.text.PolicyText

@Composable
fun PrivacyPage() = PolicyArticle(PolicyText.PRIVACY, PolicyText.PRIVACY_LEAD, PolicyText.PRIVACY_SECTIONS)
