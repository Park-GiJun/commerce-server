package com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product

import com.gijun.commerce.catalog.application.dto.condition.PublishedProductScanCondition
import com.gijun.commerce.catalog.domain.product.service.PublishedProductCursorCodec
import com.gijun.commerce.catalog.domain.product.vo.PublishedProductCursor
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.seedTree
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product.ProductFixtures.PUBLISHED_AT
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product.ProductFixtures.insertProduct
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

@DisplayName("공개 순 상품 훑기")
class PublishedProductScanTest :
    FunSpec({
        val adapter = ProductQueryPersistenceAdapter()

        suspend fun TestDatabase.scan(
            cursor: PublishedProductCursor? = null,
            limit: Int = 50,
        ) = transactions.read { adapter.findPublishedInOrder(PublishedProductScanCondition(cursor, limit)) }

        suspend fun TestDatabase.pagesOf(size: Int): List<List<String>> {
            val pages = mutableListOf<List<String>>()
            var cursor: PublishedProductCursor? = null
            do {
                val rows = scan(cursor, size + 1)
                val page = rows.take(size)
                pages += page.map { it.productId.value }
                cursor = if (rows.size > size) PublishedProductCursorCodec.after(page.last()) else null
            } while (cursor != null)
            return pages
        }

        test("공개된 상품이 없으면 비어 있다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", publishedAt = null)

                db.scan().shouldBeEmpty()
            }
        }

        test("PUBLISHED 만 공개 시각 오름차순으로 주고 동률이면 상품 번호 오름차순이다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", publishedAt = PUBLISHED_AT)
                db.insertProduct("P0002", publishedAt = PUBLISHED_AT.plusSeconds(60))
                db.insertProduct("P0003", publishedAt = PUBLISHED_AT)
                db.insertProduct("P0004", publishedAt = PUBLISHED_AT.minusSeconds(60))
                db.insertProduct("P0005", publishedAt = null)

                db.scan().map { it.productId.value } shouldContainExactly listOf("P0004", "P0001", "P0003", "P0002")
            }
        }

        test("행은 상품의 값 그대로다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", name = "머그컵", price = 12_000, imageUrl = "/images/products/mug.webp")

                val row = db.scan().single()

                row.name.value shouldBe "머그컵"
                row.price.value shouldBe 12_000L
                row.imageUrl?.value shouldBe "/images/products/mug.webp"
                row.publishedAt shouldBe PUBLISHED_AT
            }
        }

        test("페이지를 이어 붙이면 한 번에 읽은 것과 같다: 동률이 페이지 경계에 걸려도 겹치거나 빠지지 않는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                (1..7).forEach { db.insertProduct("P000$it", publishedAt = PUBLISHED_AT.plusSeconds((it / 3).toLong())) }
                val all = db.scan().map { it.productId.value }

                all shouldContainExactly (1..7).map { "P000$it" }
                listOf(1, 2, 3, 7).forEach { size -> db.pagesOf(size).flatten() shouldContainExactly all }
                db.pagesOf(3) shouldContainExactly
                    listOf(listOf("P0001", "P0002", "P0003"), listOf("P0004", "P0005", "P0006"), listOf("P0007"))
            }
        }

        test("훑는 동안 새로 공개된 상품은 뒤 페이지에 붙는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", publishedAt = PUBLISHED_AT)
                db.insertProduct("P0002", publishedAt = PUBLISHED_AT.plusSeconds(1))
                val first = db.scan(limit = 2)

                db.insertProduct("P0003", publishedAt = PUBLISHED_AT.plusSeconds(2))

                db.scan(PublishedProductCursorCodec.after(first.last())).map { it.productId.value } shouldContainExactly listOf("P0003")
            }
        }

        test("마이크로초까지 같은 공개 시각도 커서가 그대로 잇는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                val at = PUBLISHED_AT.plusNanos(123_456_000)
                db.insertProduct("P0001", publishedAt = at)
                db.insertProduct("P0002", publishedAt = at)

                val cursor =
                    PublishedProductCursorCodec.decode(
                        PublishedProductCursorCodec.encode(PublishedProductCursor(at, db.scan().first().productId)),
                    )

                db.scan(cursor).map { it.productId.value } shouldContainExactly listOf("P0002")
            }
        }
    })
