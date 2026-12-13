package com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.productcopy

import com.gijun.commerce.display.domain.productcopy.enums.BackfillSource
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.CREATED_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.insertProductCopy
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Instant
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

private object RawBackfillTable : Table("product_copy_backfill") {
    val backfillSource = varchar("source", 32)
}

@DisplayName("상품 사본 표")
class ProductCopyTableTest :
    FunSpec({
        val startedAt = Instant.parse("2026-12-13T00:00:00Z")

        suspend fun TestDatabase.start(nextCursor: String? = null): String? =
            violationOf {
                ProductCopyBackfillTable.insert {
                    it[backfillSource] = BackfillSource.CATALOG_PRODUCT
                    it[ProductCopyBackfillTable.nextCursor] = nextCursor
                    it[ProductCopyBackfillTable.startedAt] = startedAt
                }
            }

        test("넣은 사본을 읽으면 값이 그대로다") {
            TestDatabase.migrated("display").use { db ->
                db.insertProductCopy("P0001", name = "Takt Arie", price = 129_000, imageUrl = "/images/products/arie.webp")

                val row = db.transactions.read { ProductCopyTable.selectAll().where { ProductCopyTable.productId eq "P0001" }.single() }

                row[ProductCopyTable.productId] shouldBe "P0001"
                row[ProductCopyTable.categoryId] shouldBe "C0003"
                row[ProductCopyTable.name] shouldBe "Takt Arie"
                row[ProductCopyTable.price] shouldBe 129_000L
                row[ProductCopyTable.imageUrl] shouldBe "/images/products/arie.webp"
                row[ProductCopyTable.publishedAt] shouldBe CREATED_AT
            }
        }

        test("분류와 이미지는 없을 수 있다") {
            TestDatabase.migrated("display").use { db ->
                db.insertProductCopy("P0001", categoryId = null, imageUrl = null)

                val row = db.transactions.read { ProductCopyTable.selectAll().single() }
                row[ProductCopyTable.categoryId] shouldBe null
                row[ProductCopyTable.imageUrl] shouldBe null
            }
        }

        test("상품 번호 · 분류 번호 · 이름 · 가격 · 이미지 주소의 규칙을 제약으로 막는다") {
            TestDatabase.migrated("display").use { db ->
                db.violationOf { db.insertProductCopy("mug") } shouldBe "chk_product_copy_product_id"
                db.violationOf { db.insertProductCopy("P0001", categoryId = "cat") } shouldBe "chk_product_copy_category_id"
                db.violationOf { db.insertProductCopy("P0001", name = "  ") } shouldBe "chk_product_copy_name"
                db.violationOf { db.insertProductCopy("P0001", price = 0) } shouldBe "chk_product_copy_price"
                db.violationOf { db.insertProductCopy("P0001", imageUrl = "") } shouldBe "chk_product_copy_image_url"
                db.insertProductCopy("P0001")
                db.violationOf { db.insertProductCopy("P0001") } shouldBe "pk_product_copy"
            }
        }

        test("채우기 기록은 커서 없이 시작해 커서를 바꾸고 끝난 시각을 적는다") {
            TestDatabase.migrated("display").use { db ->
                db.start() shouldBe null
                db.transactions.write {
                    ProductCopyBackfillTable.update({ ProductCopyBackfillTable.backfillSource eq BackfillSource.CATALOG_PRODUCT }) {
                        it[nextCursor] = "b3BhcXVl"
                    }
                } shouldBe 1

                val running = db.transactions.read { ProductCopyBackfillTable.selectAll().single() }
                running[ProductCopyBackfillTable.nextCursor] shouldBe "b3BhcXVl"
                running[ProductCopyBackfillTable.startedAt] shouldBe startedAt
                running[ProductCopyBackfillTable.completedAt] shouldBe null

                db.transactions.write {
                    ProductCopyBackfillTable.update({ ProductCopyBackfillTable.backfillSource eq BackfillSource.CATALOG_PRODUCT }) {
                        it[nextCursor] = null
                        it[completedAt] = startedAt.plusSeconds(5)
                    }
                }
                val done = db.transactions.read { ProductCopyBackfillTable.selectAll().single() }
                done[ProductCopyBackfillTable.nextCursor] shouldBe null
                done[ProductCopyBackfillTable.completedAt] shouldBe startedAt.plusSeconds(5)
            }
        }

        test("채우기 기록은 행이 하나뿐이고, 빈 커서와 시작보다 이른 끝은 막는다") {
            TestDatabase.migrated("display").use { db ->
                db.start("") shouldBe "chk_product_copy_backfill_cursor"
                db.start() shouldBe null
                db.start() shouldBe "pk_product_copy_backfill"
                db.violationOf {
                    ProductCopyBackfillTable.update({ ProductCopyBackfillTable.backfillSource eq BackfillSource.CATALOG_PRODUCT }) {
                        it[completedAt] = startedAt.minusSeconds(1)
                    }
                } shouldBe "chk_product_copy_backfill_order"
                db.violationOf {
                    RawBackfillTable.update({ RawBackfillTable.backfillSource eq "CATALOG_PRODUCT" }) { it[backfillSource] = "ORDER" }
                } shouldBe "chk_product_copy_backfill_source"
            }
        }
    })
