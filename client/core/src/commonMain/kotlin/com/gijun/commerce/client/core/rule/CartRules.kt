package com.gijun.commerce.client.core.rule

import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.model.Cart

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

    fun withQuantities(
        cart: Cart,
        wanted: Map<String, Long>,
    ): Cart {
        if (wanted.isEmpty()) return cart
        return Cart(cart.lines.map { line -> wanted[line.productId]?.takeIf { isQuantity(it) }?.let { line.copy(quantity = it) } ?: line })
    }

    fun without(
        cart: Cart,
        productId: String,
    ): Cart = Cart(cart.lines.filter { it.productId != productId })

    fun quantityOf(
        cart: Cart,
        productId: String,
    ): Long? = cart.lines.firstOrNull { it.productId == productId }?.quantity
}
