package com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.reservation

import com.gijun.commerce.inventory.domain.reservation.enums.ReservationStatus
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.CLOSED_AT
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.MEMBER
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.MUG
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.ORDER
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.OTHER_ORDER
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.PLATE
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.RESERVED_AT
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.insertReservation
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.insertReservationLine
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.insertStockItem
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Instant
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

private object RawReservationTable : Table("reservation") {
    val orderId = varchar("order_id", 36)
    val status = varchar("status", 16)
}

@DisplayName("예약 표")
class ReservationTableTest :
    FunSpec({
        suspend fun TestDatabase.find(orderId: String): ResultRow =
            transactions.read { ReservationTable.selectAll().where { ReservationTable.orderId eq orderId }.single() }

        suspend fun TestDatabase.close(
            status: ReservationStatus,
            closedAt: Instant? = CLOSED_AT,
        ): Int =
            transactions.write {
                ReservationTable.update({
                    (ReservationTable.orderId eq ORDER) and (ReservationTable.status eq ReservationStatus.RESERVED)
                }) {
                    it[ReservationTable.status] = status
                    it[ReservationTable.closedAt] = closedAt
                }
            }

        test("넣은 예약과 줄을 읽으면 값이 그대로다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem(MUG) shouldBe null
                db.insertStockItem(PLATE) shouldBe null
                db.insertReservation() shouldBe null
                db.insertReservationLine(productId = PLATE, quantity = 1) shouldBe null
                db.insertReservationLine(productId = MUG, quantity = 2) shouldBe null

                val row = db.find(ORDER)
                row[ReservationTable.userId] shouldBe MEMBER
                row[ReservationTable.status] shouldBe ReservationStatus.RESERVED
                row[ReservationTable.reservedAt] shouldBe RESERVED_AT
                row[ReservationTable.closedAt] shouldBe null

                val lines =
                    db.transactions.read {
                        ReservationLineTable
                            .selectAll()
                            .where { ReservationLineTable.orderId eq ORDER }
                            .orderBy(ReservationLineTable.productId to SortOrder.ASC)
                            .toList()
                    }
                lines.map { it[ReservationLineTable.productId] to it[ReservationLineTable.quantity] } shouldBe
                    listOf(MUG to 2L, PLATE to 1L)
            }
        }

        test("같은 주문의 예약은 pk_reservation 으로 한 번만 들어간다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertReservation() shouldBe null

                db.insertReservation() shouldBe ReservationTable.PK
                db.insertReservation(OTHER_ORDER) shouldBe null
            }
        }

        test("확정하거나 해제하면 상태와 닫은 시각이 함께 바뀐다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertReservation() shouldBe null
                db.insertReservation(OTHER_ORDER, ReservationStatus.RELEASED, closedAt = CLOSED_AT) shouldBe null

                db.close(ReservationStatus.COMMITTED) shouldBe 1

                val row = db.find(ORDER)
                row[ReservationTable.status] shouldBe ReservationStatus.COMMITTED
                row[ReservationTable.closedAt] shouldBe CLOSED_AT
                db.find(OTHER_ORDER)[ReservationTable.status] shouldBe ReservationStatus.RELEASED
            }
        }

        test("이미 끝난 예약은 RESERVED 를 조건으로 한 UPDATE 에 걸리지 않는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertReservation() shouldBe null
                db.close(ReservationStatus.COMMITTED) shouldBe 1

                db.close(ReservationStatus.RELEASED, CLOSED_AT.plusSeconds(60)) shouldBe 0

                val row = db.find(ORDER)
                row[ReservationTable.status] shouldBe ReservationStatus.COMMITTED
                row[ReservationTable.closedAt] shouldBe CLOSED_AT
            }
        }

        test("닫은 시각 없이 끝 상태면 chk_reservation_closed_at 으로 막는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertReservation(status = ReservationStatus.COMMITTED) shouldBe "chk_reservation_closed_at"
                db.insertReservation(status = ReservationStatus.RELEASED) shouldBe "chk_reservation_closed_at"

                db.insertReservation() shouldBe null
                db.violationOf { db.close(ReservationStatus.RELEASED, closedAt = null) } shouldBe "chk_reservation_closed_at"
            }
        }

        test("RESERVED 에 닫은 시각이 있으면 chk_reservation_closed_at 으로 막는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertReservation(closedAt = CLOSED_AT) shouldBe "chk_reservation_closed_at"
            }
        }

        test("닫은 시각이 예약 시각보다 이르면 chk_reservation_closed_order 로 막는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertReservation(status = ReservationStatus.RELEASED, closedAt = RESERVED_AT.minusSeconds(1)) shouldBe
                    "chk_reservation_closed_order"
                db.insertReservation(status = ReservationStatus.RELEASED, closedAt = RESERVED_AT) shouldBe null
            }
        }

        test("목록에 없는 상태 문자열은 chk_reservation_status 로 막는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertReservation() shouldBe null

                db.violationOf {
                    RawReservationTable.update({ RawReservationTable.orderId eq ORDER }) { it[status] = "EXPIRED" }
                } shouldBe "chk_reservation_status"
            }
        }

        test("같은 주문 · 상품의 줄은 pk_reservation_line 으로 한 번만 들어간다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem() shouldBe null
                db.insertReservation() shouldBe null
                db.insertReservationLine() shouldBe null

                db.insertReservationLine(quantity = 5) shouldBe "pk_reservation_line"
            }
        }

        test("줄의 수량이 0 이하면 chk_reservation_line_quantity 로 막는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem() shouldBe null
                db.insertReservation() shouldBe null

                listOf(0L, -1L).forEach { quantity ->
                    db.insertReservationLine(quantity = quantity) shouldBe "chk_reservation_line_quantity"
                }
            }
        }

        test("예약이 없는 주문의 줄은 fk_reservation_line_reservation 으로 막는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem() shouldBe null

                db.insertReservationLine() shouldBe "fk_reservation_line_reservation"
            }
        }

        test("재고 행이 없는 상품의 줄은 fk_reservation_line_stock_item 으로 막는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertReservation() shouldBe null

                db.insertReservationLine() shouldBe "fk_reservation_line_stock_item"
            }
        }
    })
