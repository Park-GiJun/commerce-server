package com.gijun.commerce.display.application.handler

import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.display.application.dto.command.ApplyProductPublishedCommand
import com.gijun.commerce.display.application.dto.command.BackfillProductCopiesCommand
import com.gijun.commerce.display.application.dto.result.BackfillProductCopiesResult
import com.gijun.commerce.display.application.dto.result.CatalogProductPageResult
import com.gijun.commerce.display.application.port.outbound.client.CatalogProductClientPort
import com.gijun.commerce.display.domain.productcopy.model.ProductCopyModel
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.CREATED_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.insertProductCopy
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.productcopy.ProductCopyBackfillPersistenceAdapter
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.productcopy.ProductCopyBackfillTable
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.productcopy.ProductCopyCommandPersistenceAdapter
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.productcopy.ProductCopyTable
import com.gijun.commerce.shared.infrastructure.persistence.processedevent.ProcessedEventPersistenceAdapter
import com.gijun.commerce.shared.infrastructure.persistence.processedevent.ProcessedEventTable
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.flow.singleOrNull
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.selectAll

private class FakeCatalog(
    private val pages: Map<String?, CatalogProductPageResult>,
) : CatalogProductClientPort {
    val asked = mutableListOf<Pair<Int, String?>>()
    var failure: Exception? = null

    override suspend fun fetchPublishedProducts(
        size: Int,
        cursor: String?,
    ): CatalogProductPageResult {
        asked += size to cursor
        failure?.let { throw it }
        return pages.getValue(cursor)
    }
}

@DisplayName("상품 사본 명령 핸들러")
class ProductCopyCommandHandlerTest :
    FunSpec({
        val now = Instant.parse("2026-12-13T00:00:00Z")
        val consumer = "display-service.product-published"

        fun copy(
            productId: String,
            name: String = "상품 $productId",
            price: Long = 10_000,
            categoryId: String? = "C0003",
        ) = ProductCopyModel(
            productId = ProductId(productId),
            categoryId = categoryId?.let(::CategoryId),
            name = name,
            price = Money(price),
            imageUrl = ImageUrl("/images/products/$productId.webp"),
            publishedAt = CREATED_AT,
        )

        fun page(
            nextCursor: String?,
            vararg productIds: String,
        ) = CatalogProductPageResult(productIds.map { copy(it) }, nextCursor)

        fun TestDatabase.handler(
            catalog: CatalogProductClientPort = FakeCatalog(emptyMap()),
            at: Instant = now,
        ) = ProductCopyCommandHandler(
            transactions,
            ProductCopyCommandPersistenceAdapter(),
            ProductCopyBackfillPersistenceAdapter(),
            ProcessedEventPersistenceAdapter(),
            catalog,
            Clock.fixed(at, ZoneOffset.UTC),
        )

        suspend fun TestDatabase.find(productId: String): ResultRow =
            transactions.read { ProductCopyTable.selectAll().where { ProductCopyTable.productId eq productId }.single() }

        suspend fun TestDatabase.copyIds(): List<String> =
            transactions.read {
                ProductCopyTable
                    .selectAll()
                    .orderBy(ProductCopyTable.productId to SortOrder.ASC)
                    .map { it[ProductCopyTable.productId] }
                    .toList()
            }

        suspend fun TestDatabase.processed(): List<Pair<String, String>> =
            transactions.read {
                ProcessedEventTable.selectAll().map { it[ProcessedEventTable.consumer] to it[ProcessedEventTable.eventId] }.toList()
            }

        suspend fun TestDatabase.progress(): ResultRow? = transactions.read { ProductCopyBackfillTable.selectAll().singleOrNull() }

        val command = BackfillProductCopiesCommand(pageSize = 2)

        test("공개 이벤트를 받으면 사본이 생기고 멱등 기록이 함께 남는다") {
            TestDatabase.migrated("display").use { db ->
                db.handler().applyProductPublished(ApplyProductPublishedCommand("event-1", copy("P0001", price = 129_000)))

                val row = db.find("P0001")
                row[ProductCopyTable.name] shouldBe "상품 P0001"
                row[ProductCopyTable.price] shouldBe 129_000L
                row[ProductCopyTable.categoryId] shouldBe "C0003"
                row[ProductCopyTable.imageUrl] shouldBe "/images/products/P0001.webp"
                row[ProductCopyTable.publishedAt] shouldBe CREATED_AT
                db.processed() shouldContainExactly listOf(consumer to "event-1")
            }
        }

        test("분류가 없는 이벤트는 분류 없이 사본이 된다") {
            TestDatabase.migrated("display").use { db ->
                db.handler().applyProductPublished(ApplyProductPublishedCommand("event-1", copy("P0001", categoryId = null)))

                db.find("P0001")[ProductCopyTable.categoryId] shouldBe null
            }
        }

        test("같은 이벤트가 다시 오면 사본도 멱등 기록도 그대로다") {
            TestDatabase.migrated("display").use { db ->
                db.handler().applyProductPublished(ApplyProductPublishedCommand("event-1", copy("P0001", name = "처음")))

                db.handler().applyProductPublished(ApplyProductPublishedCommand("event-1", copy("P0001", name = "다시")))

                db.find("P0001")[ProductCopyTable.name] shouldBe "처음"
                db.processed().size shouldBe 1
            }
        }

        test("이미 있는 사본은 새 이벤트의 값으로 바뀐다") {
            TestDatabase.migrated("display").use { db ->
                db.insertProductCopy("P0001", name = "채우기가 넣은 이름", price = 1_000)

                db.handler().applyProductPublished(ApplyProductPublishedCommand("event-2", copy("P0001", name = "이벤트의 이름", price = 2_000)))

                db.find("P0001")[ProductCopyTable.name] shouldBe "이벤트의 이름"
                db.find("P0001")[ProductCopyTable.price] shouldBe 2_000L
                db.copyIds() shouldContainExactly listOf("P0001")
            }
        }

        test("채우기의 첫 페이지는 커서 없이 묻고 기록을 만들며 사본과 다음 커서를 함께 적는다") {
            TestDatabase.migrated("display").use { db ->
                val catalog = FakeCatalog(mapOf(null to page("c1", "P0001", "P0002")))

                val result = db.handler(catalog).backfillNextPage(command)

                result.inserted shouldBe 2
                result.completed shouldBe false
                catalog.asked shouldContainExactly listOf(2 to null)
                db.copyIds() shouldContainExactly listOf("P0001", "P0002")
                val progress = db.progress()!!
                progress[ProductCopyBackfillTable.nextCursor] shouldBe "c1"
                progress[ProductCopyBackfillTable.startedAt] shouldBe now
                progress[ProductCopyBackfillTable.completedAt] shouldBe null
            }
        }

        test("다음 페이지는 저장된 커서로 묻고, 다음 커서가 없으면 끝난 시각을 적는다") {
            TestDatabase.migrated("display").use { db ->
                val catalog =
                    FakeCatalog(
                        mapOf(
                            null to page("c1", "P0001", "P0002"),
                            "c1" to page("c2", "P0003", "P0004"),
                            "c2" to page(null, "P0005"),
                        ),
                    )

                db.handler(catalog).backfillNextPage(command).completed shouldBe false
                db.handler(catalog, now.plusSeconds(1)).backfillNextPage(command).completed shouldBe false
                val last = db.handler(catalog, now.plusSeconds(2)).backfillNextPage(command)

                last.completed shouldBe true
                last.inserted shouldBe 1
                catalog.asked shouldContainExactly listOf(2 to null, 2 to "c1", 2 to "c2")
                db.copyIds() shouldContainExactly listOf("P0001", "P0002", "P0003", "P0004", "P0005")
                val progress = db.progress()!!
                progress[ProductCopyBackfillTable.startedAt] shouldBe now
                progress[ProductCopyBackfillTable.completedAt] shouldBe now.plusSeconds(2)
            }
        }

        test("공개된 상품이 하나도 없으면 첫 페이지에서 끝난다") {
            TestDatabase.migrated("display").use { db ->
                val result = db.handler(FakeCatalog(mapOf(null to page(null)))).backfillNextPage(command)

                result shouldBe BackfillProductCopiesResult(0, true)
                db.progress()!![ProductCopyBackfillTable.completedAt] shouldBe now
            }
        }

        test("끝난 채우기는 catalog 를 부르지 않는다") {
            TestDatabase.migrated("display").use { db ->
                db.handler(FakeCatalog(mapOf(null to page(null, "P0001")))).backfillNextPage(command)
                val catalog = FakeCatalog(emptyMap())

                val result = db.handler(catalog, now.plusSeconds(60)).backfillNextPage(command)

                result.completed shouldBe true
                result.inserted shouldBe 0
                catalog.asked.shouldBeEmpty()
                db.progress()!![ProductCopyBackfillTable.completedAt] shouldBe now
            }
        }

        test("이미 있는 사본은 채우기가 덮어쓰지 않고 없는 것만 넣는다") {
            TestDatabase.migrated("display").use { db ->
                db.insertProductCopy("P0001", name = "이벤트가 넣은 이름", price = 2_000)

                val result = db.handler(FakeCatalog(mapOf(null to page(null, "P0001", "P0002")))).backfillNextPage(command)

                result.inserted shouldBe 1
                db.find("P0001")[ProductCopyTable.name] shouldBe "이벤트가 넣은 이름"
                db.find("P0001")[ProductCopyTable.price] shouldBe 2_000L
                db.copyIds() shouldContainExactly listOf("P0001", "P0002")
            }
        }

        test("조회가 실패하면 진행 자리를 넘기지 않고, 다시 하면 같은 커서로 묻는다") {
            TestDatabase.migrated("display").use { db ->
                val catalog = FakeCatalog(mapOf(null to page("c1", "P0001"), "c1" to page(null, "P0002")))
                db.handler(catalog).backfillNextPage(command)
                catalog.failure = IOException("연결할 수 없다")

                shouldThrow<IOException> { db.handler(catalog).backfillNextPage(command) }

                db.progress()!![ProductCopyBackfillTable.nextCursor] shouldBe "c1"
                db.copyIds() shouldContainExactly listOf("P0001")
                catalog.failure = null
                db.handler(catalog).backfillNextPage(command).completed shouldBe true
                catalog.asked shouldContainExactly listOf(2 to null, 2 to "c1", 2 to "c1")
                db.copyIds() shouldContainExactly listOf("P0001", "P0002")
            }
        }

        test("같은 페이지를 다시 읽어도 결과가 같다") {
            TestDatabase.migrated("display").use { db ->
                val catalog = FakeCatalog(mapOf(null to page("c1", "P0001", "P0002"), "c1" to page("c1", "P0001", "P0002")))
                db.handler(catalog).backfillNextPage(command)

                val again = db.handler(catalog).backfillNextPage(command)

                again.inserted shouldBe 0
                db.copyIds() shouldContainExactly listOf("P0001", "P0002")
                db.progress()!![ProductCopyBackfillTable.nextCursor] shouldBe "c1"
            }
        }
    })
