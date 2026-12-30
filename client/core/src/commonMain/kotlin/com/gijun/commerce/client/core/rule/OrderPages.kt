package com.gijun.commerce.client.core.rule

import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.model.OrderPage

object OrderPages {
    fun refreshed(
        page: OrderPage,
        fresh: List<Order>,
    ): OrderPage = page.copy(items = page.items.map { order -> fresh.firstOrNull { it.orderId == order.orderId } ?: order })
}
