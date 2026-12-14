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
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.r2dbc.selectAll

@DisplayName("재고 persistence 어댑터")
class StockItemPersistencePortAdaptersTest :
    FunSpec({
        val adapter = StockItemCommandPersistenceAdapter()

        suspend fun TestDatabase.stockItems(): List<StockItemModel> =
            transactions.read {
                StockItemTable
                    .selectAll()
                    .orderBy(StockItemTable.productId to SortOrder.ASC)
                    .map(StockItemTable::toModel)
                    .toList()
            }

        suspend fun TestDatabase.insertIfAbsent(model: StockItemModel): Boolean = transactions.write { adapter.insertIfAbsent(model) }

        test("재고 행이 없으면 넣고 true 다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertIfAbsent(StockItemModel.create(ProductId(MUG))) shouldBe true

                db.stockItems() shouldContainExactly listOf(StockItemModel(ProductId(MUG), Quantity.ZERO, Quantity.ZERO))
            }
        }

        test("재고 행이 이미 있으면 false 이고 가용 · 예약 수량이 그대로다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem(MUG, available = 7, reserved = 3) shouldBe null

                db.insertIfAbsent(StockItemModel.create(ProductId(MUG))) shouldBe false

                db.stockItems() shouldContainExactly listOf(StockItemModel(ProductId(MUG), Quantity(7), Quantity(3)))
            }
        }

        test("같은 상품을 두 번 넣으면 두 번째는 false 이고 한 행만 있다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertIfAbsent(StockItemModel.create(ProductId(MUG))) shouldBe true
                db.insertIfAbsent(StockItemModel.create(ProductId(MUG))) shouldBe false

                db.stockItems().size shouldBe 1
            }
        }

        test("다른 상품의 재고 행은 건드리지 않는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem(PLATE, available = 5, reserved = 2) shouldBe null

                db.insertIfAbsent(StockItemModel.create(ProductId(MUG))) shouldBe true

                db.stockItems() shouldContainExactly
                    listOf(
                        StockItemModel(ProductId(MUG), Quantity.ZERO, Quantity.ZERO),
                        StockItemModel(ProductId(PLATE), Quantity(5), Quantity(2)),
                    )
            }
        }
    })
