package com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.sales

import com.gijun.commerce.display.domain.sales.enums.BucketGranularity
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.ADMIN
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Instant
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll

@DisplayName("판매 버킷 · 구매 이력 표")
class SalesBucketTableTest :
    FunSpec({
        val minute = Instant.parse("2026-12-13T10:17:00Z")
        val hour = Instant.parse("2026-12-13T10:00:00Z")

        suspend fun TestDatabase.bucket(
            granularity: BucketGranularity,
            bucketStart: Instant,
            quantity: Long = 2,
            productId: String = "P0001",
        ): String? =
            violationOf {
                SalesBucketTable.insert {
                    it[SalesBucketTable.granularity] = granularity
                    it[SalesBucketTable.productId] = productId
                    it[SalesBucketTable.bucketStart] = bucketStart
                    it[SalesBucketTable.quantity] = quantity
                }
            }

        suspend fun TestDatabase.purchase(
            quantity: Long = 1,
            firstPaidAt: Instant = minute,
            lastPaidAt: Instant = minute,
        ): String? =
            violationOf {
                MemberPurchaseTable.insert {
                    it[userId] = ADMIN
                    it[productId] = "P0001"
                    it[MemberPurchaseTable.quantity] = quantity
                    it[MemberPurchaseTable.firstPaidAt] = firstPaidAt
                    it[MemberPurchaseTable.lastPaidAt] = lastPaidAt
                }
            }

        test("분 · 시 버킷은 그 단위로 내림한 시각으로 들어가고 값이 그대로 읽힌다") {
            TestDatabase.migrated("display").use { db ->
                db.bucket(BucketGranularity.MINUTE, minute) shouldBe null
                db.bucket(BucketGranularity.HOUR, hour, quantity = 5) shouldBe null
                db.bucket(BucketGranularity.MINUTE, hour, productId = "P0002") shouldBe null

                val row =
                    db.transactions.read {
                        SalesBucketTable
                            .selectAll()
                            .where { SalesBucketTable.granularity eq BucketGranularity.HOUR }
                            .single()
                    }
                row[SalesBucketTable.productId] shouldBe "P0001"
                row[SalesBucketTable.bucketStart] shouldBe hour
                row[SalesBucketTable.quantity] shouldBe 5L
            }
        }

        test("단위로 내림하지 않은 시각은 chk_sales_bucket_start 로 막는다") {
            TestDatabase.migrated("display").use { db ->
                db.bucket(BucketGranularity.MINUTE, minute.plusSeconds(1)) shouldBe "chk_sales_bucket_start"
                db.bucket(BucketGranularity.MINUTE, minute.plusMillis(1)) shouldBe "chk_sales_bucket_start"
                db.bucket(BucketGranularity.HOUR, minute) shouldBe "chk_sales_bucket_start"
            }
        }

        test("같은 단위 · 상품 · 시각의 버킷은 하나이고 수량은 0보다 크다") {
            TestDatabase.migrated("display").use { db ->
                db.bucket(BucketGranularity.MINUTE, minute) shouldBe null

                db.bucket(BucketGranularity.MINUTE, minute) shouldBe "pk_sales_bucket"
                db.bucket(BucketGranularity.HOUR, hour, quantity = 0) shouldBe "chk_sales_bucket_quantity"
                db.bucket(BucketGranularity.HOUR, hour, productId = "mug") shouldBe "chk_sales_bucket_product_id"
            }
        }

        test("구매 이력은 회원 · 상품마다 한 행이고 값이 그대로 읽힌다") {
            TestDatabase.migrated("display").use { db ->
                db.purchase(quantity = 3, lastPaidAt = minute.plusSeconds(60)) shouldBe null

                val row = db.transactions.read { MemberPurchaseTable.selectAll().single() }
                row[MemberPurchaseTable.userId] shouldBe ADMIN
                row[MemberPurchaseTable.productId] shouldBe "P0001"
                row[MemberPurchaseTable.quantity] shouldBe 3L
                row[MemberPurchaseTable.firstPaidAt] shouldBe minute
                row[MemberPurchaseTable.lastPaidAt] shouldBe minute.plusSeconds(60)
                db.purchase() shouldBe "pk_member_purchase"
            }
        }

        test("구매 이력의 수량은 0보다 크고 처음 결제는 마지막 결제보다 늦지 않다") {
            TestDatabase.migrated("display").use { db ->
                db.purchase(quantity = 0) shouldBe "chk_member_purchase_quantity"
                db.purchase(firstPaidAt = minute.plusSeconds(1)) shouldBe "chk_member_purchase_paid_order"
            }
        }
    })
