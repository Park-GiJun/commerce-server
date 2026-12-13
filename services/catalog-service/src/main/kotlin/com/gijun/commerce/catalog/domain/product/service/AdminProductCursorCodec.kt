package com.gijun.commerce.catalog.domain.product.service

import com.gijun.commerce.catalog.domain.product.model.ProductModel
import com.gijun.commerce.catalog.domain.product.vo.AdminProductCursor
import com.gijun.commerce.contracts.vo.ProductId
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.Base64

object AdminProductCursorCodec {
    private const val SEPARATOR = "|"
    private const val PARTS = 3
    private const val ORDER = "CREATED"

    fun after(last: ProductModel): AdminProductCursor = AdminProductCursor(last.createdAt, last.productId)

    fun encode(cursor: AdminProductCursor): String {
        val plain = listOf(ORDER, cursor.createdAt.toString(), cursor.productId.value).joinToString(SEPARATOR)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(plain.toByteArray(Charsets.UTF_8))
    }

    fun decode(raw: String): AdminProductCursor {
        val parts =
            try {
                String(Base64.getUrlDecoder().decode(raw), Charsets.UTF_8).split(SEPARATOR)
            } catch (e: IllegalArgumentException) {
                throw IllegalArgumentException("풀 수 없는 커서다", e)
            }
        require(parts.size == PARTS) { "풀 수 없는 커서다" }
        val (order, createdAt, productId) = parts
        require(order == ORDER) { "관리자 상품 목록의 커서가 아니다: $order" }
        return AdminProductCursor(instantOf(createdAt), ProductId(productId))
    }

    private fun instantOf(key: String): Instant =
        try {
            Instant.parse(key)
        } catch (e: DateTimeParseException) {
            throw IllegalArgumentException("풀 수 없는 커서다", e)
        }
}
