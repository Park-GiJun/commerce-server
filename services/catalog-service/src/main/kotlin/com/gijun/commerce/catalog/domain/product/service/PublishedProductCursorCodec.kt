package com.gijun.commerce.catalog.domain.product.service

import com.gijun.commerce.catalog.domain.product.model.ProductModel
import com.gijun.commerce.catalog.domain.product.vo.PublishedProductCursor
import com.gijun.commerce.contracts.vo.ProductId
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.Base64

object PublishedProductCursorCodec {
    private const val KIND = "PUBLISHED_ASC"
    private const val SEPARATOR = "|"
    private const val PARTS = 3

    fun after(last: ProductModel): PublishedProductCursor =
        PublishedProductCursor(
            publishedAt = checkNotNull(last.publishedAt) { "공개되지 않은 상품은 목록에 없다: ${last.productId}" },
            productId = last.productId,
        )

    fun encode(cursor: PublishedProductCursor): String {
        val plain = listOf(KIND, cursor.publishedAt.toString(), cursor.productId.value).joinToString(SEPARATOR)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(plain.toByteArray(Charsets.UTF_8))
    }

    fun decode(raw: String): PublishedProductCursor {
        val parts =
            try {
                String(Base64.getUrlDecoder().decode(raw), Charsets.UTF_8).split(SEPARATOR)
            } catch (e: IllegalArgumentException) {
                throw IllegalArgumentException("풀 수 없는 커서다", e)
            }
        require(parts.size == PARTS) { "풀 수 없는 커서다" }
        val (kind, publishedAt, productId) = parts
        require(kind == KIND) { "다른 목록의 커서다: $kind" }
        return PublishedProductCursor(instantOf(publishedAt), ProductId(productId))
    }

    private fun instantOf(key: String): Instant =
        try {
            Instant.parse(key)
        } catch (e: DateTimeParseException) {
            throw IllegalArgumentException("풀 수 없는 커서다", e)
        }
}
