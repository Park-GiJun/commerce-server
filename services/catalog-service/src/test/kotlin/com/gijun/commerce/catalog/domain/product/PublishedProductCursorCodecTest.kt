package com.gijun.commerce.catalog.domain.product

import com.gijun.commerce.catalog.domain.product.enums.ProductSort
import com.gijun.commerce.catalog.domain.product.service.ProductCursorCodec
import com.gijun.commerce.catalog.domain.product.service.PublishedProductCursorCodec
import com.gijun.commerce.catalog.domain.product.vo.ProductCursor
import com.gijun.commerce.catalog.domain.product.vo.PublishedProductCursor
import com.gijun.commerce.contracts.vo.ProductId
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldMatch
import java.time.Instant
import java.util.Base64

@DisplayName("공개 순 상품 커서 코덱")
class PublishedProductCursorCodecTest :
    FunSpec({
        val publishedAt = Instant.parse("2026-12-05T01:02:03.123456Z")

        fun encoded(plain: String): String = Base64.getUrlEncoder().withoutPadding().encodeToString(plain.toByteArray())

        test("커서는 왕복하고 주소에 그대로 실을 수 있는 글자만 쓴다") {
            listOf(
                PublishedProductCursor(publishedAt, ProductId("P0042")),
                PublishedProductCursor(Instant.parse("2026-12-05T00:00:00Z"), ProductId("P123456789")),
            ).forEach { cursor ->
                val raw = PublishedProductCursorCodec.encode(cursor)
                raw shouldMatch Regex("^[A-Za-z0-9_-]+$")
                PublishedProductCursorCodec.decode(raw) shouldBe cursor
            }
        }

        test("공개 목록의 커서는 내부 조회의 커서로 받지 않는다") {
            val latest = ProductCursorCodec.encode(ProductCursor.Latest(publishedAt, ProductId("P0042")))

            ProductCursorCodec.decode(latest, ProductSort.LATEST).productId shouldBe ProductId("P0042")
            shouldThrow<IllegalArgumentException> { PublishedProductCursorCodec.decode(latest) }
        }

        test("풀 수 없는 커서는 IllegalArgumentException 이다") {
            listOf(
                "",
                "!!!",
                "abc",
                encoded("PUBLISHED_ASC|2026-12-05T00:00:00Z"),
                encoded("PUBLISHED_ASC|어제|P0001"),
                encoded("PUBLISHED_ASC|2026-12-05T00:00:00Z|X0001"),
                encoded("PUBLISHED_ASC|2026-12-05T00:00:00Z|P0001|더"),
            ).forEach { raw -> shouldThrow<IllegalArgumentException> { PublishedProductCursorCodec.decode(raw) } }
        }
    })
