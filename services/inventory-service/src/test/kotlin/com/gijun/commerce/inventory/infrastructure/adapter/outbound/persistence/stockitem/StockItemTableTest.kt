package com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.stockitem

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.Quantity
import com.gijun.commerce.inventory.domain.stockitem.model.StockItemModel
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.MUG
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.PLATE
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.insertStockItem
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greaterEq
import org.jetbrains.exposed.v1.core.minus
import org.jetbrains.exposed.v1.core.plus
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

@DisplayName("재고 표")
class StockItemTableTest :
    FunSpec({
        suspend fun TestDatabase.find(productId: String): ResultRow =
            transactions.read { StockItemTable.selectAll().where { StockItemTable.productId eq productId }.single() }

        test("넣은 재고를 읽으면 가용 · 예약 수량이 그대로다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem() shouldBe null
                db.insertStockItem(PLATE, available = 7, reserved = 3) shouldBe null

                val mug = db.find(MUG)
                mug[StockItemTable.availableQuantity] shouldBe 0L
                mug[StockItemTable.reservedQuantity] shouldBe 0L

                val plate = db.find(PLATE)
                plate[StockItemTable.productId] shouldBe PLATE
                plate[StockItemTable.availableQuantity] shouldBe 7L
                plate[StockItemTable.reservedQuantity] shouldBe 3L
            }
        }

        test("행을 모델로 읽으면 상품 번호와 두 수량이 값 타입으로 담긴다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem(PLATE, available = 7, reserved = 3) shouldBe null

                StockItemTable.toModel(db.find(PLATE)) shouldBe StockItemModel(ProductId(PLATE), Quantity(7), Quantity(3))
            }
        }

        test("모델을 넣고 다시 읽으면 같은 모델이다") {
            TestDatabase.migrated("inventory").use { db ->
                val model = StockItemModel(ProductId(MUG), Quantity(4), Quantity(1))

                db.transactions.write { StockItemTable.insert { assign(it, model) } }

                StockItemTable.toModel(db.find(MUG)) shouldBe model
            }
        }

        test("같은 상품의 재고는 pk_stock_item 으로 한 행만 들어간다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem() shouldBe null

                db.insertStockItem(available = 5) shouldBe "pk_stock_item"
            }
        }

        test("P 와 네 자리 이상 숫자가 아닌 상품 번호는 chk_stock_item_product_id 로 막는다") {
            TestDatabase.migrated("inventory").use { db ->
                listOf("P001", "p0001", "C0001", "P00A1").forEach { id ->
                    db.insertStockItem(id) shouldBe "chk_stock_item_product_id"
                }
            }
        }

        test("가용 수량이 음수면 chk_stock_item_available_quantity 로 막는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem(available = -1) shouldBe StockItemTable.CHK_AVAILABLE_QUANTITY

                db.insertStockItem(available = 2) shouldBe null
                db.violationOf {
                    StockItemTable.update({ StockItemTable.productId eq MUG }) {
                        it[availableQuantity] = availableQuantity - 3L
                        it[reservedQuantity] = reservedQuantity + 3L
                    }
                } shouldBe StockItemTable.CHK_AVAILABLE_QUANTITY
                db.find(MUG)[StockItemTable.availableQuantity] shouldBe 2L
            }
        }

        test("예약 수량이 음수면 chk_stock_item_reserved_quantity 로 막는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem(reserved = -1) shouldBe StockItemTable.CHK_RESERVED_QUANTITY

                db.insertStockItem(available = 2, reserved = 1) shouldBe null
                db.violationOf {
                    StockItemTable.update({ StockItemTable.productId eq MUG }) { it[reservedQuantity] = reservedQuantity - 2L }
                } shouldBe StockItemTable.CHK_RESERVED_QUANTITY
                db.find(MUG)[StockItemTable.reservedQuantity] shouldBe 1L
            }
        }

        test("가용 수량이 충분할 때만 조건부 UPDATE 가 가용에서 예약으로 옮긴다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem(available = 5) shouldBe null

                suspend fun reserve(quantity: Long): Int =
                    db.transactions.write {
                        StockItemTable.update({
                            (StockItemTable.productId eq MUG) and (StockItemTable.availableQuantity greaterEq quantity)
                        }) {
                            it[availableQuantity] = availableQuantity - quantity
                            it[reservedQuantity] = reservedQuantity + quantity
                        }
                    }

                reserve(3) shouldBe 1
                reserve(3) shouldBe 0

                val row = db.find(MUG)
                row[StockItemTable.availableQuantity] shouldBe 2L
                row[StockItemTable.reservedQuantity] shouldBe 3L
            }
        }
    })
