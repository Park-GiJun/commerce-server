package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.ProductSort
import com.gijun.commerce.client.core.model.ProductQuery

internal data class ProductRecordPage(
    val items: List<ProductRecord>,
    val nextCursor: String?,
)

internal object ProductCursor {
    private const val SEPARATOR = '~'

    fun encode(
        sort: ProductSort,
        record: ProductRecord,
    ): String = sortValue(sort, record).toString() + SEPARATOR + record.productId

    fun decode(cursor: String): Pair<Long, String> {
        val value = cursor.substringBefore(SEPARATOR, "").toLongOrNull()
        val productId = cursor.substringAfter(SEPARATOR, "")
        if (value == null || !CommerceRules.isProductId(productId)) fail(ApiErrorCode.INVALID_REQUEST)
        return value to productId
    }

    fun sortValue(
        sort: ProductSort,
        record: ProductRecord,
    ): Long =
        when (sort) {
            ProductSort.LATEST -> record.publishedAt ?: 0L
            ProductSort.PRICE_ASC, ProductSort.PRICE_DESC -> record.price
        }
}

internal fun productOrder(sort: ProductSort): Comparator<ProductRecord> =
    when (sort) {
        ProductSort.LATEST ->
            compareByDescending<ProductRecord> { ProductCursor.sortValue(sort, it) }.thenByDescending { it.productId }
        ProductSort.PRICE_ASC -> compareBy<ProductRecord> { it.price }.thenBy { it.productId }
        ProductSort.PRICE_DESC -> compareByDescending<ProductRecord> { it.price }.thenBy { it.productId }
    }

internal fun DemoState.productPage(query: ProductQuery): ProductRecordPage {
    if (!CommerceRules.isProductPageSize(query.size)) fail(ApiErrorCode.INVALID_REQUEST)
    val keyword = query.q?.trim().orEmpty()
    if (keyword.isNotEmpty() && !CommerceRules.isSearchQuery(keyword)) fail(ApiErrorCode.INVALID_REQUEST)
    val order = productOrder(query.sort)
    val matched =
        publishedProducts(query.categoryId)
            .filter { keyword.isEmpty() || it.name.contains(keyword, ignoreCase = true) }
            .sortedWith(order)
    val rest =
        query.cursor?.let { cursor ->
            val (value, productId) = ProductCursor.decode(cursor)
            matched.filter { isAfter(query.sort, it, value, productId) }
        } ?: matched
    val items = rest.take(query.size)
    val next = if (rest.size > query.size) ProductCursor.encode(query.sort, items.last()) else null
    return ProductRecordPage(items, next)
}

private fun isAfter(
    sort: ProductSort,
    record: ProductRecord,
    value: Long,
    productId: String,
): Boolean {
    val own = ProductCursor.sortValue(sort, record)
    return when (sort) {
        ProductSort.LATEST -> own < value || (own == value && record.productId < productId)
        ProductSort.PRICE_ASC -> own > value || (own == value && record.productId > productId)
        ProductSort.PRICE_DESC -> own < value || (own == value && record.productId > productId)
    }
}
