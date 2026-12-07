package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.rule.CartRules

internal fun DemoState.cartOf(userId: String): List<CartLineRecord> =
    cartLines.filter { it.userId == userId }.sortedWith(compareBy({ it.addedAt }, { it.productId }))

internal fun DemoState.setCartLine(
    userId: String,
    productId: String,
    quantity: Long,
    now: Long,
): DemoState {
    if (!CartRules.isQuantity(quantity)) fail(ApiErrorCode.INVALID_REQUEST)
    val product =
        try {
            findProduct(productId).takeIf { it.status == ProductStatus.PUBLISHED }
        } catch (e: ApiException) {
            if (e.errorCode != ApiErrorCode.PRODUCT_NOT_FOUND) throw e
            null
        }
    if (product == null) throw ApiException.ofStatus(ApiException.NOT_FOUND, "공개된 상품만 장바구니에 담을 수 있습니다")
    val mine = cartOf(userId)
    val existing = mine.firstOrNull { it.productId == productId }
    if (existing != null) {
        val updated = existing.copy(quantity = quantity, updatedAt = now)
        return copy(cartLines = cartLines.map { if (it.userId == userId && it.productId == productId) updated else it })
    }
    if (!CartRules.canAddLine(mine.size)) fail(ApiErrorCode.CART_LINE_LIMIT)
    return copy(cartLines = cartLines + CartLineRecord(userId, productId, quantity, now, now))
}

internal fun DemoState.removeCartLine(
    userId: String,
    productId: String,
): DemoState = copy(cartLines = cartLines.filterNot { it.userId == userId && it.productId == productId })

internal fun DemoState.clearOrderedCartLines(order: OrderRecord): DemoState {
    val ordered = order.lines.map { it.productId }.toSet()
    return copy(
        cartLines =
            cartLines.filterNot {
                it.userId == order.userId && it.productId in ordered && it.updatedAt <= order.placedAt
            },
    )
}
