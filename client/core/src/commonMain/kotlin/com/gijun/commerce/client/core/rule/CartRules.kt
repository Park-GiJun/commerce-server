package com.gijun.commerce.client.core.rule

import com.gijun.commerce.client.contract.CommerceRules

object CartRules {
    fun isQuantity(quantity: Long): Boolean = quantity in CommerceRules.CART_QUANTITY_MIN..CommerceRules.CART_QUANTITY_MAX

    fun canAddLine(lineCount: Int): Boolean = lineCount < CommerceRules.CART_LINE_LIMIT

    fun quantityAfterAdd(
        current: Long,
        added: Long,
    ): Long {
        require(current in 0..CommerceRules.CART_QUANTITY_MAX) { "담긴 수량이 범위를 벗어났습니다" }
        require(isQuantity(added)) { "담을 수량이 범위를 벗어났습니다" }
        return minOf(current + added, CommerceRules.CART_QUANTITY_MAX)
    }
}
