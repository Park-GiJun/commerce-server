package com.gijun.commerce.catalog.application.handler

import com.gijun.commerce.catalog.application.dto.query.ListAdminProductsQuery
import com.gijun.commerce.catalog.application.dto.result.AdminProductPageResult
import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.domain.product.vo.PageSize
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.CREATED_AT
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.LEAF
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.MIDDLE
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.TOP
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.active
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.seedTree
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryQueryPersistenceAdapter
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryTable
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product.ProductFixtures
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product.ProductFixtures.PUBLISHED_AT
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product.ProductFixtures.insertProduct
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product.ProductQueryPersistenceAdapter
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product.ProductTable
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import java.time.Instant
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.update

@DisplayName("카탈로그 관리자 조회 핸들러")
class CatalogAdminQueryHandlerTest :
    FunSpec({
        val registeredAt = ProductFixtures.CREATED_AT

        fun TestDatabase.categoryHandler() = CategoryQueryHandler(transactions, CategoryQueryPersistenceAdapter())

        fun TestDatabase.productHandler() =
            ProductQueryHandler(transactions, ProductQueryPersistenceAdapter(), CategoryQueryPersistenceAdapter())

        suspend fun TestDatabase.deactivate(categoryId: String) {
            transactions.write {
                CategoryTable.update({ CategoryTable.categoryId eq categoryId }) {
                    it[status] = CategoryStatus.INACTIVE
                    it[deactivatedAt] = CREATED_AT.plusSeconds(10)
                }
            }
        }

        suspend fun TestDatabase.publish(
            productId: String,
            publishedAt: Instant = PUBLISHED_AT,
        ) {
            transactions.write {
                ProductTable.update({ ProductTable.productId eq productId }) {
                    it[status] = ProductStatus.PUBLISHED
                    it[ProductTable.publishedAt] = publishedAt
                    it[updatedAt] = publishedAt
                }
            }
        }

        suspend fun TestDatabase.pagesOf(
            size: Int,
            status: ProductStatus? = null,
            between: suspend (Int) -> Unit = {},
        ): List<AdminProductPageResult> {
            val handler = productHandler()
            val pages = mutableListOf<AdminProductPageResult>()
            var query: ListAdminProductsQuery? = ListAdminProductsQuery(status, PageSize(size))
            while (query != null) {
                val page = handler.listAdminProducts(query)
                pages += page
                between(pages.size)
                query = page.nextCursor?.let { query.copy(cursor = it) }
            }
            return pages
        }

        fun List<AdminProductPageResult>.ids(): List<List<String>> = map { page -> page.items.map { it.productId.value } }

        test("관리자의 분류 나무에는 비활성 분류가 나오고 분류마다 상태가 실린다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.transactions.write {
                    CategoryTable.insert { active(it, "C0004", 3, MIDDLE, "접시", createdAt = CREATED_AT.plusSeconds(1)) }
                    CategoryTable.insert { active(it, "C0005", 1, null, "가전", createdAt = CREATED_AT.plusSeconds(2)) }
                }
                db.deactivate(LEAF)
                db.deactivate("C0005")

                val tree = db.categoryHandler().getAdminCategoryTree()

                tree.map { it.categoryId.value to it.status } shouldContainExactly
                    listOf(TOP to CategoryStatus.ACTIVE, "C0005" to CategoryStatus.INACTIVE)
                val middle = tree.first().children.single()
                middle.categoryId shouldBe CategoryId(MIDDLE)
                middle.status shouldBe CategoryStatus.ACTIVE
                middle.children.map { it.categoryId.value to it.status } shouldContainExactly
                    listOf(LEAF to CategoryStatus.INACTIVE, "C0004" to CategoryStatus.ACTIVE)
                middle.children.first().parentId shouldBe CategoryId(MIDDLE)
                middle.children.first().depth shouldBe 3
                tree.last().children.shouldBeEmpty()
                db
                    .categoryHandler()
                    .getCategoryTree()
                    .map { it.categoryId.value } shouldContainExactly listOf(TOP)
            }
        }

        test("분류가 없으면 관리자의 분류 나무는 비어 있다") {
            TestDatabase.migrated("catalog").use { db ->
                db.categoryHandler().getAdminCategoryTree().shouldBeEmpty()
            }
        }

        test("관리자의 상품 목록에는 DRAFT 와 PUBLISHED 가 함께 나오고 행에 상태가 실린다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", name = "머그컵", price = 12_000, imageUrl = "/images/products/mug.webp")
                db.insertProduct("P0002", publishedAt = null, createdAt = registeredAt.plusSeconds(1))

                val page = db.productHandler().listAdminProducts(ListAdminProductsQuery())

                page.items.map { it.productId.value to it.status } shouldContainExactly
                    listOf("P0002" to ProductStatus.DRAFT, "P0001" to ProductStatus.PUBLISHED)
                page.items.first().publishedAt shouldBe null
                val mug = page.items.last()
                mug.categoryId shouldBe CategoryId(LEAF)
                mug.name.value shouldBe "머그컵"
                mug.price shouldBe Money(12_000)
                mug.imageUrl shouldBe ImageUrl("/images/products/mug.webp")
                mug.publishedAt shouldBe PUBLISHED_AT
                page.nextCursor shouldBe null
            }
        }

        test("상품이 없으면 빈 목록이고 커서가 없다") {
            TestDatabase.migrated("catalog").use { db ->
                val page = db.productHandler().listAdminProducts(ListAdminProductsQuery())

                page.items.shouldBeEmpty()
                page.nextCursor shouldBe null
            }
        }

        test("status 를 주면 그 상태의 상품만 준다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", publishedAt = null)
                db.insertProduct("P0002")
                db.insertProduct("P0003", publishedAt = null)
                db.insertProduct("P0004")

                db.pagesOf(size = 50, status = ProductStatus.DRAFT).ids() shouldContainExactly listOf(listOf("P0003", "P0001"))
                db.pagesOf(size = 50, status = ProductStatus.PUBLISHED).ids() shouldContainExactly listOf(listOf("P0004", "P0002"))
                db.pagesOf(size = 50).ids() shouldContainExactly listOf(listOf("P0004", "P0003", "P0002", "P0001"))
            }
        }

        test("순서는 등록 시각 내림차순이고 동률이면 상품 번호 내림차순이다. 공개 시각은 순서에 쓰지 않는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", createdAt = registeredAt.plusSeconds(30), publishedAt = null)
                db.insertProduct("P0002", createdAt = registeredAt, publishedAt = PUBLISHED_AT.plusSeconds(900))
                db.insertProduct("P0003", createdAt = registeredAt.plusSeconds(10), publishedAt = null)
                db.insertProduct("P0004", createdAt = registeredAt.plusSeconds(10), publishedAt = PUBLISHED_AT)
                db.insertProduct("P0005", createdAt = registeredAt.plusSeconds(10), publishedAt = null)
                db.insertProduct("P0006", createdAt = registeredAt.plusSeconds(20), publishedAt = PUBLISHED_AT.plusSeconds(1))

                db.pagesOf(size = 50).ids() shouldContainExactly
                    listOf(listOf("P0001", "P0006", "P0005", "P0004", "P0003", "P0002"))
            }
        }

        test("커서로 끝까지 읽으면 행이 겹치거나 빠지지 않는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                val expected =
                    (1..23)
                        .map { number ->
                            val productId = "P%04d".format(number)
                            db.insertProduct(
                                productId,
                                createdAt = registeredAt.plusMillis((number / 4).toLong()).plusNanos(1_000),
                                publishedAt = if (number % 3 == 0) null else PUBLISHED_AT,
                            )
                            productId to number / 4
                        }.sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenByDescending { it.first })
                        .map { it.first }

                listOf(1, 2, 4, 5, 7, 23, 50).forEach { size ->
                    val pages = db.pagesOf(size)

                    pages.ids().flatten() shouldContainExactly expected
                    pages.dropLast(1).forEach { it.items.size shouldBe size }
                    pages.last().nextCursor shouldBe null
                }
                val drafts = expected.filter { it.removePrefix("P").toInt() % 3 == 0 }
                db.pagesOf(size = 3, status = ProductStatus.DRAFT).ids().flatten() shouldContainExactly drafts
            }
        }

        test("마지막 페이지가 size 로 꽉 차면 커서 없이 끝난다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                (1..4).forEach { db.insertProduct("P%04d".format(it), publishedAt = null) }

                db.pagesOf(size = 2).ids() shouldContainExactly listOf(listOf("P0004", "P0003"), listOf("P0002", "P0001"))
            }
        }

        test("페이지 사이에 공개된 상품은 status 로 좁힌 목록에서 빠질 수 있지만 행이 겹치지 않는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                (1..6).forEach { db.insertProduct("P%04d".format(it), publishedAt = null) }

                val pages =
                    db.pagesOf(size = 2, status = ProductStatus.DRAFT) { read ->
                        if (read == 1) {
                            db.publish("P0005")
                            db.publish("P0003")
                        }
                    }

                pages.ids() shouldContainExactly listOf(listOf("P0006", "P0005"), listOf("P0004", "P0002"), listOf("P0001"))
            }
        }

        test("페이지 사이에 새로 등록된 상품은 뒤 페이지에 나오지 않는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                (1..4).forEach { db.insertProduct("P%04d".format(it), publishedAt = null) }

                val pages =
                    db.pagesOf(size = 2) { read ->
                        if (read == 1) db.insertProduct("P0009", publishedAt = null, createdAt = registeredAt.plusSeconds(60))
                    }

                pages.ids() shouldContainExactly listOf(listOf("P0004", "P0003"), listOf("P0002", "P0001"))
            }
        }
    })
