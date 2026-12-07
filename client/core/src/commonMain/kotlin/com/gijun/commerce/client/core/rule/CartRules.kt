package com.gijun.commerce.client.core.rule

import com.gijun.commerce.client.contract.CommerceRules

object CartRules {
    fun isQuantity(quantity: Long): Boolean = quantity in CommerceRules.CART_QUANTITY_MIN..CommerceRules.CART_QUANTITY_MAX

    fun canAddLine(lineCount: Int): Boolean = lineCount < CommerceRules.CART_LINE_LIMIT
}
