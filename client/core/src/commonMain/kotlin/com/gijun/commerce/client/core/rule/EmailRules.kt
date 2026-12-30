package com.gijun.commerce.client.core.rule

import com.gijun.commerce.client.contract.CommerceRules

object EmailRules {
    fun normalize(text: String): String = text.trim().lowercase()

    fun isEmail(text: String): Boolean = CommerceRules.isEmail(normalize(text))
}
