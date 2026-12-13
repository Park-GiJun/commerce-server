package com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product

import com.gijun.commerce.catalog.application.dto.condition.PublishedProductSearchCondition
import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.product.enums.ProductSort
import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.domain.product.model.ProductModel
import com.gijun.commerce.catalog.domain.product.service.ProductCursorCodec
import com.gijun.commerce.catalog.domain.product.vo.ProductDescription
import com.gijun.commerce.catalog.domain.product.vo.ProductName
import com.gijun.commerce.catalog.domain.product.vo.SearchKeyword
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryCommandPersistenceAdapter
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.LEAF
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.MIDDLE
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.TOP
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.active
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.seedTree
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryTable
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product.ProductFixtures.PUBLISHED_AT
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product.ProductFixtures.insertProduct
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.core.CustomFunction
import org.jetbrains.exposed.v1.core.LongColumnType
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.longLiteral
import org.jetbrains.exposed.v1.core.stringLiteral
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.select
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

@DisplayName("상품 영속성 어댑터")
class ProductPersistencePortAdaptersTest :
    FunSpec({
        val adapter = ProductQueryPersistenceAdapter()

        fun condition(
            categoryId: String? = null,
            keyword: String? = null,
            sort: ProductSort = ProductSort.LATEST,
            limit: Int = 50,
        ) = PublishedProductSearchCondition(categoryId?.let(::CategoryId), keyword?.let(::SearchKeyword), sort, null, limit)

        suspend fun TestDatabase.find(condition: PublishedProductSearchCondition): List<ProductModel> =
            transactions.query { adapter.findPublished(condition) }

        suspend fun TestDatabase.ids(condition: PublishedProductSearchCondition): List<String> = find(condition).map { it.productId.value }

        suspend fun TestDatabase.pagesOf(
            sort: ProductSort,
            size: Int,
            base: PublishedProductSearchCondition = condition(sort = sort),
        ): List<List<String>> {
            val pages = mutableListOf<List<String>>()
            var cursor = base.cursor
            do {
                val rows = find(base.copy(cursor = cursor, limit = size + 1))
                val page = rows.take(size)
                pages += page.map { it.productId.value }
                cursor = if (rows.size > size) ProductCursorCodec.after(sort, page.last()) else null
            } while (cursor != null)
            return pages
        }

        suspend fun TestDatabase.deactivate(categoryId: String) {
            transactions.write {
                CategoryTable.update({ CategoryTable.categoryId eq categoryId }) {
                    it[status] = CategoryStatus.INACTIVE
                    it[deactivatedAt] = CategoryFixtures.CREATED_AT.plusSeconds(10)
                }
            }
        }

        suspend fun TestDatabase.seedWideTree() {
            seedTree()
            transactions.write {
                CategoryTable.insert { active(it, "C0004", 3, MIDDLE, "접시") }
                CategoryTable.insert { active(it, "C0005", 2, TOP, "조리 도구") }
                CategoryTable.insert { active(it, "C0006", 3, "C0005", "냄비") }
                CategoryTable.insert { active(it, "C0007", 1, null, "가전") }
                CategoryTable.insert { active(it, "C0008", 2, "C0007", "주방 가전") }
                CategoryTable.insert { active(it, "C0009", 3, "C0008", "토스터") }
            }
        }

        test("공개된 상품 하나를 모델로 읽는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", name = "머그컵", price = 12_000, imageUrl = "/images/products/mug.webp")

                val found = db.transactions.query { adapter.findPublishedById(ProductId("P0001")) }

                found?.productId shouldBe ProductId("P0001")
                found?.categoryId shouldBe CategoryId(LEAF)
                found?.name shouldBe ProductName("머그컵")
                found?.description shouldBe ProductDescription("설명 P0001")
                found?.price shouldBe Money(12_000)
                found?.imageUrl shouldBe ImageUrl("/images/products/mug.webp")
                found?.publishedAt shouldBe PUBLISHED_AT
            }
        }

        test("없는 상품과 DRAFT 상품은 읽지 않는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", publishedAt = null)

                db.transactions.query { adapter.findPublishedById(ProductId("P0001")) } shouldBe null
                db.transactions.query { adapter.findPublishedById(ProductId("P9999")) } shouldBe null
            }
        }

        test("분류가 비활성이 돼도 공개된 상품의 상세와 분류 없는 목록은 그대로다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001")
                db.deactivate(LEAF)

                db.transactions.query { adapter.findPublishedById(ProductId("P0001")) }?.productId shouldBe ProductId("P0001")
                db.ids(condition()) shouldContainExactly listOf("P0001")
            }
        }

        test("목록은 PUBLISHED 만 준다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001")
                db.insertProduct("P0002", publishedAt = null)

                db.ids(condition()) shouldContainExactly listOf("P0001")
            }
        }

        test("LATEST 는 공개 시각 내림차순이고 동률이면 상품 번호 내림차순이다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", publishedAt = PUBLISHED_AT)
                db.insertProduct("P0002", publishedAt = PUBLISHED_AT.plusSeconds(60))
                db.insertProduct("P0003", publishedAt = PUBLISHED_AT)
                db.insertProduct("P0004", publishedAt = PUBLISHED_AT.minusSeconds(60))

                db.ids(condition(sort = ProductSort.LATEST)) shouldContainExactly listOf("P0002", "P0003", "P0001", "P0004")
            }
        }

        test("PRICE_ASC 는 가격 오름차순이고 동률이면 상품 번호 오름차순이다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", price = 30_000)
                db.insertProduct("P0002", price = 10_000)
                db.insertProduct("P0003", price = 30_000)
                db.insertProduct("P0004", price = 20_000)

                db.ids(condition(sort = ProductSort.PRICE_ASC)) shouldContainExactly listOf("P0002", "P0004", "P0001", "P0003")
            }
        }

        test("PRICE_DESC 는 가격 내림차순이고 동률이면 상품 번호 오름차순이다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", price = 30_000)
                db.insertProduct("P0002", price = 10_000)
                db.insertProduct("P0003", price = 30_000)
                db.insertProduct("P0004", price = 20_000)

                db.ids(condition(sort = ProductSort.PRICE_DESC)) shouldContainExactly listOf("P0001", "P0003", "P0004", "P0002")
            }
        }

        test("정렬 셋 모두 페이지를 이어 붙이면 한 번에 읽은 것과 같다: 동률이 페이지 경계에 걸려도 겹치거나 빠지지 않는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                (1..23).forEach { n ->
                    db.insertProduct(
                        productId = "P%04d".format(n),
                        price = 10_000L * (n % 4 + 1),
                        publishedAt = PUBLISHED_AT.plusSeconds(60L * (n % 5)),
                    )
                }

                ProductSort.entries.forEach { sort ->
                    val all = db.ids(condition(sort = sort, limit = 100))
                    all.size shouldBe 23
                    listOf(1, 4, 5, 23, 50).forEach { size ->
                        val pages = db.pagesOf(sort, size)
                        pages.flatten() shouldContainExactly all
                        pages.dropLast(1).forEach { it.size shouldBe size }
                    }
                }
            }
        }

        test("마이크로초까지 같은 공개 시각도 커서가 그대로 잇는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                val precise = PUBLISHED_AT.plusNanos(123_456_000)
                (1..5).forEach { db.insertProduct("P000$it", publishedAt = precise) }

                db.pagesOf(ProductSort.LATEST, 2).flatten() shouldContainExactly listOf("P0005", "P0004", "P0003", "P0002", "P0001")
            }
        }

        test("검색어는 상품명의 부분 일치이고 대소문자를 가리지 않는다. 설명은 보지 않는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", name = "USB-C 허브")
                db.insertProduct("P0002", name = "무선 마우스", description = "usb 동글")
                db.insertProduct("P0003", name = "Usb 메모리")

                db.ids(condition(keyword = "usb")) shouldContainExactlyInAnyOrder listOf("P0001", "P0003")
                db.ids(condition(keyword = "마우스")) shouldContainExactly listOf("P0002")
                db.ids(condition(keyword = "무선마우스")).shouldBeEmpty()
            }
        }

        test("검색어의 % · _ · 역슬래시는 글자 그대로 찾는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", name = "할인 50% 쿠폰")
                db.insertProduct("P0002", name = "할인 500 쿠폰")
                db.insertProduct("P0003", name = "A_B 케이블")
                db.insertProduct("P0004", name = "AxB 케이블")
                db.insertProduct("P0005", name = """C\D 어댑터""")
                db.insertProduct("P0006", name = "CD 어댑터")

                db.ids(condition(keyword = "50%")) shouldContainExactly listOf("P0001")
                db.ids(condition(keyword = "%")) shouldContainExactly listOf("P0001")
                db.ids(condition(keyword = "A_B")) shouldContainExactly listOf("P0003")
                db.ids(condition(keyword = "_")) shouldContainExactly listOf("P0003")
                db.ids(condition(keyword = """C\D""")) shouldContainExactly listOf("P0005")
                db.ids(condition(keyword = """\""")) shouldContainExactly listOf("P0005")
            }
        }

        test("대 · 중 · 소분류로 거르면 그 아래 소분류의 상품이 모두 나온다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedWideTree()
                db.insertProduct("P0001", categoryId = LEAF)
                db.insertProduct("P0002", categoryId = "C0004")
                db.insertProduct("P0003", categoryId = "C0006")
                db.insertProduct("P0004", categoryId = "C0009")

                db.ids(condition(categoryId = LEAF)) shouldContainExactly listOf("P0001")
                db.ids(condition(categoryId = MIDDLE)) shouldContainExactlyInAnyOrder listOf("P0001", "P0002")
                db.ids(condition(categoryId = TOP)) shouldContainExactlyInAnyOrder listOf("P0001", "P0002", "P0003")
                db.ids(condition(categoryId = "C0007")) shouldContainExactly listOf("P0004")
                db.ids(condition()) shouldContainExactlyInAnyOrder listOf("P0001", "P0002", "P0003", "P0004")
            }
        }

        test("분류로 거를 때 비활성 소분류의 상품은 빠진다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedWideTree()
                db.insertProduct("P0001", categoryId = LEAF)
                db.insertProduct("P0002", categoryId = "C0004")
                db.deactivate("C0004")

                db.ids(condition(categoryId = MIDDLE)) shouldContainExactly listOf("P0001")
                db.ids(condition(categoryId = TOP)) shouldContainExactly listOf("P0001")
                db.ids(condition(categoryId = "C0004")).shouldBeEmpty()
            }
        }

        test("분류 · 검색어 · 정렬 · 커서를 함께 쓴다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedWideTree()
                db.insertProduct("P0001", name = "흰 머그컵", price = 9_000, categoryId = LEAF)
                db.insertProduct("P0002", name = "검은 머그컵", price = 7_000, categoryId = LEAF)
                db.insertProduct("P0003", name = "머그컵 받침", price = 7_000, categoryId = "C0004")
                db.insertProduct("P0004", name = "유리컵", price = 5_000, categoryId = LEAF)
                db.insertProduct("P0005", name = "머그컵 토스터", price = 1_000, categoryId = "C0009")

                val base = condition(categoryId = TOP, keyword = "머그컵", sort = ProductSort.PRICE_ASC)

                db.pagesOf(ProductSort.PRICE_ASC, 2, base) shouldContainExactly listOf(listOf("P0002", "P0003"), listOf("P0001"))
            }
        }

        test("상품 번호는 시퀀스에서 받아 P 와 네 자리 이상 숫자로 매긴다") {
            TestDatabase.migrated("catalog").use { db ->
                val commandAdapter = ProductCommandPersistenceAdapter()

                db.transactions.write { listOf(commandAdapter.nextProductId(), commandAdapter.nextProductId()) } shouldBe
                    listOf(ProductId("P0001"), ProductId("P0002"))
            }
        }

        test("넣은 DRAFT 상품은 공개 조회에 나오지 않고, 행은 모델 그대로다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                val commandAdapter = ProductCommandPersistenceAdapter()
                val leaf = db.transactions.write { CategoryCommandPersistenceAdapter().findByIdForShare(CategoryId(LEAF)) }!!
                val product =
                    ProductModel.create(
                        productId = ProductId("P0001"),
                        category = leaf,
                        name = ProductName("흰 머그컵"),
                        description = ProductDescription("350ml"),
                        price = Money(12_000),
                        imageUrl = ImageUrl("/images/mug.webp"),
                        createdAt = PUBLISHED_AT,
                        createdBy = UserId(CategoryFixtures.CREATED_BY),
                    )

                db.transactions.write { commandAdapter.insert(product) }

                db.transactions.query { adapter.findPublishedById(ProductId("P0001")) } shouldBe null
                db.transactions.read {
                    ProductTable
                        .selectAll()
                        .where { ProductTable.productId eq "P0001" }
                        .map(ProductTable::toModel)
                        .single()
                } shouldBe product
            }
        }

        test("잠그고 읽은 DRAFT 상품을 공개로 바꾸면 상태 · 공개 시각 · 고친 시각 · 고친 행위자만 바뀌고, 이미 공개된 상품은 바꾸지 않는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", publishedAt = null)
                val commandAdapter = ProductCommandPersistenceAdapter()
                val leaf = db.transactions.write { CategoryCommandPersistenceAdapter().findByIdForShare(CategoryId(LEAF)) }!!
                val publisher = UserId("33333333-3333-4333-8333-333333333333")
                val draft = db.transactions.write { commandAdapter.findByIdForUpdate(ProductId("P0001")) }!!
                val published = draft.publish(leaf, PUBLISHED_AT, publisher)

                db.transactions.write { commandAdapter.findByIdForUpdate(ProductId("P9999")) } shouldBe null
                db.transactions.write { commandAdapter.markPublished(published) } shouldBe true
                db.transactions.write { commandAdapter.markPublished(published.copy(updatedAt = PUBLISHED_AT.plusSeconds(1))) } shouldBe
                    false

                db.transactions.write { commandAdapter.findByIdForUpdate(ProductId("P0001")) } shouldBe published
                published shouldBe
                    draft.copy(
                        status = ProductStatus.PUBLISHED,
                        updatedAt = PUBLISHED_AT,
                        updatedBy = publisher,
                        publishedAt = PUBLISHED_AT,
                    )
            }
        }

        test("시퀀스가 9999 를 넘으면 상품 번호의 숫자가 다섯 자리로 늘어난다") {
            TestDatabase.migrated("catalog").use { db ->
                val commandAdapter = ProductCommandPersistenceAdapter()
                val setval = CustomFunction("setval", LongColumnType(), stringLiteral("product_id_seq"), longLiteral(9_998))
                db.transactions.write { Table.Dual.select(setval).single() }

                db.transactions.write { listOf(commandAdapter.nextProductId(), commandAdapter.nextProductId()) } shouldBe
                    listOf(ProductId("P9999"), ProductId("P10000"))
            }
        }

        test("소분류가 아니거나 없는 분류의 상품을 넣으면 fk_product_category 로 막힌다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                val commandAdapter = ProductCommandPersistenceAdapter()
                val product =
                    ProductModel(
                        productId = ProductId("P0001"),
                        categoryId = CategoryId(LEAF),
                        name = ProductName("흰 머그컵"),
                        description = ProductDescription(""),
                        price = Money(12_000),
                        imageUrl = null,
                        status = ProductStatus.DRAFT,
                        createdAt = PUBLISHED_AT,
                        createdBy = UserId(CategoryFixtures.CREATED_BY),
                        updatedAt = PUBLISHED_AT,
                        updatedBy = UserId(CategoryFixtures.CREATED_BY),
                        publishedAt = null,
                    )

                listOf(TOP, MIDDLE, "C9999").forEach { id ->
                    db.violationOf { commandAdapter.insert(product.copy(categoryId = CategoryId(id))) } shouldBe "fk_product_category"
                }
            }
        }

        test("같은 상품 번호를 두 번 넣으면 pk_product 로 막힌다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", publishedAt = null)
                val commandAdapter = ProductCommandPersistenceAdapter()
                val leaf = db.transactions.write { CategoryCommandPersistenceAdapter().findByIdForShare(CategoryId(LEAF)) }!!
                val product =
                    ProductModel.create(
                        productId = ProductId("P0001"),
                        category = leaf,
                        name = ProductName("흰 머그컵"),
                        description = ProductDescription(""),
                        price = Money(12_000),
                        imageUrl = null,
                        createdAt = PUBLISHED_AT,
                        createdBy = UserId(CategoryFixtures.CREATED_BY),
                    )

                db.violationOf { commandAdapter.insert(product) } shouldBe "pk_product"
            }
        }
    })
