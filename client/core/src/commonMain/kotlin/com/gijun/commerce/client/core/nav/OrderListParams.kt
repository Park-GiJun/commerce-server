package com.gijun.commerce.client.core.nav

import com.gijun.commerce.client.contract.ApiQuery
import com.gijun.commerce.client.contract.OrderStatus

data class OrderListParams(
    val status: OrderStatus? = null,
) {
    fun toSearch(): String = status?.let { "?" + ApiQuery.STATUS + "=" + PercentCodec.encode(it.name) }.orEmpty()

    fun toUrl(): String = Route.ORDERS_URL + toSearch()

    companion object {
        val FILTERS: List<OrderStatus> =
            listOf(
                OrderStatus.PENDING,
                OrderStatus.AWAITING_PAYMENT,
                OrderStatus.PAID,
                OrderStatus.SHIPPED,
                OrderStatus.DELIVERED,
                OrderStatus.CANCELLED,
                OrderStatus.REJECTED,
            )

        fun parse(search: String): OrderListParams = OrderListParams(OrderStatus.of(PercentCodec.query(search)[ApiQuery.STATUS]))
    }
}
