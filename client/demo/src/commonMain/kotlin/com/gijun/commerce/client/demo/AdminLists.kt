package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.model.AdminProductQuery
import com.gijun.commerce.client.core.model.AdminShipmentQuery

internal data class ShipmentRecordPage(
    val items: List<ShipmentRecord>,
    val nextCursor: String?,
)

internal object CreatedCursor {
    private const val SEPARATOR = '~'

    fun encode(
        createdAt: Long,
        id: String,
    ): String = createdAt.toString() + SEPARATOR + id

    fun decode(
        cursor: String,
        isId: (String) -> Boolean,
    ): Pair<Long, String> {
        val createdAt = cursor.substringBefore(SEPARATOR, "").toLongOrNull()
        val id = cursor.substringAfter(SEPARATOR, "")
        if (createdAt == null || !isId(id)) fail(ApiErrorCode.INVALID_REQUEST)
        return createdAt to id
    }
}

internal fun DemoState.adminProductPage(query: AdminProductQuery): ProductRecordPage {
    val page =
        newestFirst(
            rows = products.filter { query.status == null || it.status == query.status },
            size = query.size,
            cursor = query.cursor,
            createdAt = { it.createdAt },
            id = { it.productId },
            isId = CommerceRules::isProductId,
        )
    return ProductRecordPage(page.first, page.second)
}

internal fun DemoState.adminShipmentPage(query: AdminShipmentQuery): ShipmentRecordPage {
    val page =
        newestFirst(
            rows = shipments.filter { query.status == null || it.status == query.status },
            size = query.size,
            cursor = query.cursor,
            createdAt = { it.createdAt },
            id = { it.shipmentId },
            isId = CommerceRules::isShipmentId,
        )
    return ShipmentRecordPage(page.first, page.second)
}

internal fun <T> newestFirst(
    rows: List<T>,
    size: Int,
    cursor: String?,
    createdAt: (T) -> Long,
    id: (T) -> String,
    isId: (String) -> Boolean,
): Pair<List<T>, String?> {
    if (!CommerceRules.isPageSize(size)) fail(ApiErrorCode.INVALID_REQUEST)
    val sorted = rows.sortedWith(compareByDescending<T> { createdAt(it) }.thenByDescending { id(it) })
    val rest =
        cursor?.let {
            val (at, last) = CreatedCursor.decode(it, isId)
            sorted.filter { row -> createdAt(row) < at || (createdAt(row) == at && id(row) < last) }
        } ?: sorted
    val items = rest.take(size)
    val next = if (rest.size > size) items.last().let { CreatedCursor.encode(createdAt(it), id(it)) } else null
    return items to next
}
