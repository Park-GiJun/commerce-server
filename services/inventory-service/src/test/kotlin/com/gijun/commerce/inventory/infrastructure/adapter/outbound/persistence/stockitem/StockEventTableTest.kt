package com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.stockitem

import com.gijun.commerce.inventory.domain.stockitem.enums.StockEventType
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.MUG
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.ORDER
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.OTHER_ORDER
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.PLATE
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.RECEIPT_KEY
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.RESERVED_AT
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.insertStockEvent
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.insertStockItem
import com.gijun.commerce.shared.infrastructure.persistence.instant
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll

private object RawStockEventTable : Table("stock_event") {
    val productId = varchar("product_id", 10)
    val seq = long("seq")
    val eventType = varchar("event_type", 16)
    val availableDelta = long("available_delta")
    val reservedDelta = long("reserved_delta")
    val refId = varchar("ref_id", 64)
    val occurredAt = instant("occurred_at")
}

@DisplayName("재고 원장 표")
class StockEventTableTest :
    FunSpec({
        test("입고 · 예약 · 해제 · 확정을 차례로 넣고 읽으면 값이 그대로이고 델타의 합이 수량이다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem() shouldBe null
                db.insertStockEvent(StockEventType.RECEIVE, 10, 0, seq = 1, refId = RECEIPT_KEY) shouldBe null
                db.insertStockEvent(StockEventType.RESERVE, -4, 4, seq = 2, refId = ORDER) shouldBe null
                db.insertStockEvent(StockEventType.RESERVE, -3, 3, seq = 3, refId = OTHER_ORDER) shouldBe null
                db.insertStockEvent(
                    StockEventType.RELEASE,
                    4,
                    -4,
                    seq = 4,
                    refId = ORDER,
                    occurredAt = RESERVED_AT.plusSeconds(60),
                ) shouldBe
                    null
                db.insertStockEvent(StockEventType.COMMIT, 0, -3, seq = 5, refId = OTHER_ORDER) shouldBe null

                val rows =
                    db.transactions.read {
                        StockEventTable
                            .selectAll()
                            .where { StockEventTable.productId eq MUG }
                            .orderBy(StockEventTable.seq to SortOrder.ASC)
                            .toList()
                    }

                rows.map { it[StockEventTable.seq] } shouldBe listOf(1L, 2L, 3L, 4L, 5L)
                rows.map { it[StockEventTable.eventType] } shouldBe
                    listOf(
                        StockEventType.RECEIVE,
                        StockEventType.RESERVE,
                        StockEventType.RESERVE,
                        StockEventType.RELEASE,
                        StockEventType.COMMIT,
                    )
                rows[0][StockEventTable.refId] shouldBe RECEIPT_KEY
                rows[0][StockEventTable.occurredAt] shouldBe RESERVED_AT
                rows[3][StockEventTable.availableDelta] shouldBe 4L
                rows[3][StockEventTable.reservedDelta] shouldBe -4L
                rows[3][StockEventTable.refId] shouldBe ORDER
                rows[3][StockEventTable.occurredAt] shouldBe RESERVED_AT.plusSeconds(60)
                rows.sumOf { it[StockEventTable.availableDelta] } shouldBe 7L
                rows.sumOf { it[StockEventTable.reservedDelta] } shouldBe 0L
            }
        }

        test("같은 상품의 같은 순번은 pk_stock_event 로 한 번만 들어간다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem() shouldBe null
                db.insertStockItem(PLATE) shouldBe null
                db.insertStockEvent(StockEventType.RECEIVE, 10, 0, seq = 1, refId = RECEIPT_KEY) shouldBe null

                db.insertStockEvent(StockEventType.RECEIVE, 5, 0, seq = 1, refId = "receipt-key-2") shouldBe StockEventTable.PK
                db.insertStockEvent(StockEventType.RECEIVE, 5, 0, seq = 1, refId = RECEIPT_KEY, productId = PLATE) shouldBe null
            }
        }

        test("같은 종류 · 참조 · 상품의 줄은 uq_stock_event_type_ref_product 로 한 번만 들어간다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem() shouldBe null
                db.insertStockItem(PLATE) shouldBe null
                db.insertStockEvent(StockEventType.RECEIVE, 10, 0, seq = 1, refId = RECEIPT_KEY) shouldBe null
                db.insertStockEvent(StockEventType.RESERVE, -2, 2, seq = 2, refId = ORDER) shouldBe null

                db.insertStockEvent(StockEventType.RECEIVE, 10, 0, seq = 3, refId = RECEIPT_KEY) shouldBe
                    StockEventTable.UQ_TYPE_REF_PRODUCT
                db.insertStockEvent(StockEventType.RESERVE, -2, 2, seq = 3, refId = ORDER) shouldBe StockEventTable.UQ_TYPE_REF_PRODUCT
            }
        }

        test("종류나 상품이 다르면 같은 참조로 줄을 더 넣을 수 있다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem() shouldBe null
                db.insertStockItem(PLATE) shouldBe null
                db.insertStockEvent(StockEventType.RESERVE, -2, 2, seq = 1, refId = ORDER) shouldBe null

                db.insertStockEvent(StockEventType.RELEASE, 2, -2, seq = 2, refId = ORDER) shouldBe null
                db.insertStockEvent(StockEventType.RESERVE, -1, 1, seq = 1, refId = ORDER, productId = PLATE) shouldBe null
            }
        }

        test("재고 행이 없는 상품의 줄은 fk_stock_event_stock_item 으로 막는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockEvent(StockEventType.RECEIVE, 10, 0, refId = RECEIPT_KEY) shouldBe "fk_stock_event_stock_item"
            }
        }

        test("순번이 1보다 작으면 chk_stock_event_seq 로 막는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem() shouldBe null

                listOf(0L, -1L).forEach { seq ->
                    db.insertStockEvent(StockEventType.RECEIVE, 10, 0, seq = seq, refId = RECEIPT_KEY) shouldBe "chk_stock_event_seq"
                }
            }
        }

        test("참조가 비어 있으면 chk_stock_event_ref_id 로 막는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem() shouldBe null

                listOf("", "  ").forEach { refId ->
                    db.insertStockEvent(StockEventType.RECEIVE, 10, 0, refId = refId) shouldBe "chk_stock_event_ref_id"
                }
            }
        }

        test("참조는 64자까지 받는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem() shouldBe null

                db.insertStockEvent(StockEventType.RECEIVE, 10, 0, refId = "k".repeat(64)) shouldBe null
            }
        }

        test("입고의 델타가 (+q, 0) 이 아니면 chk_stock_event_type_deltas 로 막는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem() shouldBe null

                listOf(0L to 0L, -5L to 0L, 5L to 5L, 5L to -5L).forEach { (available, reserved) ->
                    db.insertStockEvent(StockEventType.RECEIVE, available, reserved, refId = RECEIPT_KEY) shouldBe
                        "chk_stock_event_type_deltas"
                }
            }
        }

        test("예약의 델타가 (-q, +q) 가 아니면 chk_stock_event_type_deltas 로 막는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem() shouldBe null

                listOf(0L to 0L, 2L to -2L, -2L to 0L, -2L to 3L, -2L to -2L).forEach { (available, reserved) ->
                    db.insertStockEvent(StockEventType.RESERVE, available, reserved) shouldBe "chk_stock_event_type_deltas"
                }
            }
        }

        test("해제의 델타가 (+q, -q) 가 아니면 chk_stock_event_type_deltas 로 막는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem() shouldBe null

                listOf(0L to 0L, -2L to 2L, 2L to 0L, 2L to -3L, 2L to 2L).forEach { (available, reserved) ->
                    db.insertStockEvent(StockEventType.RELEASE, available, reserved) shouldBe "chk_stock_event_type_deltas"
                }
            }
        }

        test("확정의 델타가 (0, -q) 가 아니면 chk_stock_event_type_deltas 로 막는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem() shouldBe null

                listOf(0L to 0L, 0L to 2L, -2L to -2L, 2L to -2L).forEach { (available, reserved) ->
                    db.insertStockEvent(StockEventType.COMMIT, available, reserved) shouldBe "chk_stock_event_type_deltas"
                }
            }
        }

        test("목록에 없는 종류 문자열은 chk_stock_event_event_type 으로 막는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem() shouldBe null

                db.violationOf {
                    RawStockEventTable.insert {
                        it[productId] = MUG
                        it[seq] = 1
                        it[eventType] = "ADJUST"
                        it[availableDelta] = 1
                        it[reservedDelta] = 0
                        it[refId] = RECEIPT_KEY
                        it[occurredAt] = RESERVED_AT
                    }
                } shouldBe "chk_stock_event_event_type"
            }
        }
    })
