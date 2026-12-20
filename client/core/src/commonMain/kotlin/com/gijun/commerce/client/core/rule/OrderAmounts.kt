package com.gijun.commerce.client.core.rule

import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.model.Cart
import com.gijun.commerce.client.core.model.ExactMath

data class OrderAmounts(
    val itemsAmount: Long,
    val shippingFee: Long,
    val totalAmount: Long,
) {
    val withinLimit: Boolean get() = totalAmount <= CommerceRules.ORDER_AMOUNT_LIMIT

    companion object {
        private const val PERCENT = 100L

        fun lineAmount(
            unitPrice: Long,
            quantity: Long,
        ): Long = ExactMath.multiply(unitPrice, quantity)

        fun shippingFee(itemsAmount: Long): Long =
            if (itemsAmount >= CommerceRules.FREE_SHIPPING_THRESHOLD) 0L else CommerceRules.SHIPPING_FEE

        fun untilFreeShipping(itemsAmount: Long): Long = maxOf(CommerceRules.FREE_SHIPPING_THRESHOLD - itemsAmount, 0L)

        fun freeShippingPercent(itemsAmount: Long): Int =
            (itemsAmount.coerceIn(0L, CommerceRules.FREE_SHIPPING_THRESHOLD) * PERCENT / CommerceRules.FREE_SHIPPING_THRESHOLD).toInt()

        fun of(lineAmounts: List<Long>): OrderAmounts {
            val items = lineAmounts.fold(0L) { sum, amount -> ExactMath.add(sum, amount) }
            val fee = shippingFee(items)
            return OrderAmounts(items, fee, ExactMath.add(items, fee))
        }

        fun of(cart: Cart): OrderAmounts = of(cart.lines.map { it.lineAmount })
    }
}
