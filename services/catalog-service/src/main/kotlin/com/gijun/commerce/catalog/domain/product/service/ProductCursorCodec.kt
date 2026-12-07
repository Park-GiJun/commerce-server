package com.gijun.commerce.catalog.domain.product.service

import com.gijun.commerce.catalog.domain.product.enums.ProductSort
import com.gijun.commerce.catalog.domain.product.model.ProductModel
import com.gijun.commerce.catalog.domain.product.vo.ProductCursor
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.Base64

object ProductCursorCodec {
    private const val SEPARATOR = "|"
    private const val PARTS = 3

    fun after(
        sort: ProductSort,
        last: ProductModel,
    ): ProductCursor =
        when (sort) {
            ProductSort.LATEST -> {
                ProductCursor.Latest(
                    publishedAt = checkNotNull(last.publishedAt) { "공개되지 않은 상품은 목록에 없다: ${last.productId}" },
                    productId = last.productId,
                )
            }

            ProductSort.PRICE_ASC, ProductSort.PRICE_DESC -> {
                ProductCursor.Price(sort, last.price, last.productId)
            }
        }

    fun encode(cursor: ProductCursor): String {
        val key =
            when (cursor) {
                is ProductCursor.Latest -> cursor.publishedAt.toString()
                is ProductCursor.Price -> cursor.price.value.toString()
            }
        val plain = listOf(cursor.sort.name, key, cursor.productId.value).joinToString(SEPARATOR)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(plain.toByteArray(Charsets.UTF_8))
    }

    fun decode(
        raw: String,
        sort: ProductSort,
    ): ProductCursor {
        val parts =
            try {
                String(Base64.getUrlDecoder().decode(raw), Charsets.UTF_8).split(SEPARATOR)
            } catch (e: IllegalArgumentException) {
                throw IllegalArgumentException("풀 수 없는 커서다", e)
            }
        require(parts.size == PARTS) { "풀 수 없는 커서다" }
        val (cursorSort, key, productId) = parts
        require(cursorSort == sort.name) { "다른 정렬의 커서다: $cursorSort" }
        return when (sort) {
            ProductSort.LATEST -> ProductCursor.Latest(instantOf(key), ProductId(productId))
            ProductSort.PRICE_ASC, ProductSort.PRICE_DESC -> ProductCursor.Price(sort, Money(longOf(key)), ProductId(productId))
        }
    }

    private fun instantOf(key: String): Instant =
        try {
            Instant.parse(key)
        } catch (e: DateTimeParseException) {
            throw IllegalArgumentException("풀 수 없는 커서다", e)
        }

    private fun longOf(key: String): Long = requireNotNull(key.toLongOrNull()) { "풀 수 없는 커서다" }
}
