package com.gijun.commerce.client.core.rule

import com.gijun.commerce.client.contract.CommerceRules

object CardNumber {
    fun isValid(value: String): Boolean = value.length == CommerceRules.CARD_NUMBER_LENGTH && value.all { it in '0'..'9' }

    fun last4(value: String): String = value.takeLast(CommerceRules.CARD_LAST_DIGITS)
}
