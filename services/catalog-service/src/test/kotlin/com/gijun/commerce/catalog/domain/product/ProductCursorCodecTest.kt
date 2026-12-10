package com.gijun.commerce.catalog.domain.product

import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.catalog.domain.product.enums.ProductSort
import com.gijun.commerce.catalog.domain.product.service.ProductCursorCodec
import com.gijun.commerce.catalog.domain.product.vo.PageSize
import com.gijun.commerce.catalog.domain.product.vo.ProductCursor
import com.gijun.commerce.catalog.domain.product.vo.ProductDescription
import com.gijun.commerce.catalog.domain.product.vo.ProductName
import com.gijun.commerce.catalog.domain.product.vo.SearchKeyword
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldMatch
import java.time.Instant
import java.util.Base64

@DisplayName("상품 커서 코덱")
class ProductCursorCodecTest :
    FunSpec({
        val latest = ProductCursor.Latest(Instant.parse("2026-12-05T01:02:03.123456Z"), ProductId("P0042"))

        fun encoded(plain: String): String = Base64.getUrlEncoder().withoutPadding().encodeToString(plain.toByteArray())

        test("커서는 정렬마다 왕복하고 주소에 그대로 실을 수 있는 글자만 쓴다") {
            val cursors =
                listOf(
                    latest,
                    ProductCursor.Price(ProductSort.PRICE_ASC, Money(89_000), ProductId("P0001")),
                    ProductCursor.Price(ProductSort.PRICE_DESC, Money(1), ProductId("P123456789")),
                )
            cursors.forEach { cursor ->
                val raw = ProductCursorCodec.encode(cursor)
                raw shouldMatch Regex("^[A-Za-z0-9_-]+$")
                ProductCursorCodec.decode(raw, cursor.sort) shouldBe cursor
            }
        }

        test("다른 정렬로 받은 커서는 풀지 않는다") {
            val raw = ProductCursorCodec.encode(latest)
            shouldThrow<IllegalArgumentException> { ProductCursorCodec.decode(raw, ProductSort.PRICE_ASC) }
            val price = ProductCursorCodec.encode(ProductCursor.Price(ProductSort.PRICE_ASC, Money(1_000), ProductId("P0001")))
            shouldThrow<IllegalArgumentException> { ProductCursorCodec.decode(price, ProductSort.PRICE_DESC) }
        }

        test("풀 수 없는 커서는 IllegalArgumentException 이다") {
            val broken =
                listOf(
                    "",
                    "!!!",
                    "abc",
                    encoded("LATEST|2026-12-05T00:00:00Z"),
                    encoded("LATEST|어제|P0001"),
                    encoded("LATEST|2026-12-05T00:00:00Z|X0001"),
                    encoded("LATEST|2026-12-05T00:00:00Z|P0001|더"),
                )
            broken.forEach { raw -> shouldThrow<IllegalArgumentException> { ProductCursorCodec.decode(raw, ProductSort.LATEST) } }
            listOf(encoded("PRICE_ASC|천원|P0001"), encoded("PRICE_ASC|-1|P0001")).forEach { raw ->
                shouldThrow<IllegalArgumentException> { ProductCursorCodec.decode(raw, ProductSort.PRICE_ASC) }
            }
        }

        test("가격 커서는 가격 정렬에만 만든다") {
            shouldThrow<IllegalArgumentException> { ProductCursor.Price(ProductSort.LATEST, Money(1), ProductId("P0001")) }
        }

        test("정렬은 이름 그대로만 받는다") {
            ProductSort.of("PRICE_DESC") shouldBe ProductSort.PRICE_DESC
            ProductSort.DEFAULT shouldBe ProductSort.LATEST
            listOf("latest", "PRICE", "").forEach { shouldThrow<IllegalArgumentException> { ProductSort.of(it) } }
        }

        test("페이지 크기는 1~50 이고 기본은 20 이다") {
            PageSize.DEFAULT.value shouldBe 20
            listOf(1, 50).forEach { PageSize(it).value shouldBe it }
            listOf(0, 51, -1).forEach { shouldThrow<IllegalArgumentException> { PageSize(it) } }
        }

        test("상품 이름은 1~100자, 설명은 0~1,000자이고 앞뒤 공백을 지워 만든다") {
            ProductName.of("  머그컵 ").value shouldBe "머그컵"
            ProductName("가".repeat(100)).value.length shouldBe 100
            listOf("", " 머그컵", "가".repeat(101)).forEach { shouldThrow<IllegalArgumentException> { ProductName(it) } }
            shouldThrow<IllegalArgumentException> { ProductName.of("   ") }
            ProductDescription.of("  ").value shouldBe ""
            ProductDescription("가".repeat(1_000)).value.length shouldBe 1_000
            listOf("설명 ", "가".repeat(1_001)).forEach { shouldThrow<IllegalArgumentException> { ProductDescription(it) } }
        }

        test("분류 이름은 앞뒤 공백을 지운 뒤 1~30자다") {
            CategoryName.of(" 키보드 ").value shouldBe "키보드"
            CategoryName("가".repeat(30)).value.length shouldBe 30
            listOf("", "키보드 ", "가".repeat(31)).forEach { shouldThrow<IllegalArgumentException> { CategoryName(it) } }
        }

        test("검색어는 앞뒤 공백을 지운 뒤 1~50자이고, 지운 뒤 비면 없는 것과 같다") {
            SearchKeyword.ofOrNull(null) shouldBe null
            SearchKeyword.ofOrNull("   ") shouldBe null
            SearchKeyword.ofOrNull("  머그컵 ")?.value shouldBe "머그컵"
            SearchKeyword.ofOrNull("가".repeat(50))?.value?.length shouldBe 50
            shouldThrow<IllegalArgumentException> { SearchKeyword.ofOrNull("가".repeat(51)) }
        }
    })
