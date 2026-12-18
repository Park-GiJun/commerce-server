package com.gijun.commerce.inventory.application.handler

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.Quantity
import com.gijun.commerce.inventory.application.dto.command.CreateStockItemCommand
import com.gijun.commerce.inventory.application.port.outbound.persistence.StockItemCommandPersistencePort
import com.gijun.commerce.inventory.domain.stockitem.model.StockItemModel
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.MUG
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.PLATE
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.InventoryFixtures.insertStockItem
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.stockitem.StockItemCommandPersistenceAdapter
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.stockitem.StockItemTable
import com.gijun.commerce.shared.infrastructure.persistence.processedevent.ProcessedEventPersistenceAdapter
import com.gijun.commerce.shared.infrastructure.persistence.processedevent.ProcessedEventTable
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

private class FailingStockItems : StockItemCommandPersistencePort {
    override suspend fun insertIfAbsent(model: StockItemModel): Boolean = throw IllegalStateException("재고 행을 쓸 수 없다")
}

@DisplayName("재고 명령 핸들러")
class StockItemCommandHandlerTest :
    FunSpec({
        val consumer = "inventory-service.product-published"

        fun command(productId: String) = CreateStockItemCommand(eventId = "product-published:$productId", productId = ProductId(productId))

        fun TestDatabase.handler(stockItems: StockItemCommandPersistencePort = StockItemCommandPersistenceAdapter()) =
            StockItemCommandHandler(transactions, stockItems, ProcessedEventPersistenceAdapter())

        suspend fun TestDatabase.stockItems(): List<StockItemModel> =
            transactions.read {
                StockItemTable
                    .selectAll()
                    .orderBy(StockItemTable.productId to SortOrder.ASC)
                    .map(StockItemTable::toModel)
                    .toList()
            }

        suspend fun TestDatabase.processed(): List<Pair<String, String>> =
            transactions.read {
                ProcessedEventTable
                    .selectAll()
                    .orderBy(ProcessedEventTable.eventId to SortOrder.ASC)
                    .map { it[ProcessedEventTable.consumer] to it[ProcessedEventTable.eventId] }
                    .toList()
            }

        test("공개 이벤트를 받으면 가용 · 예약이 0 인 재고 행이 생기고 멱등 기록이 함께 남는다") {
            TestDatabase.migrated("inventory").use { db ->
                db.handler().createStockItem(command(MUG))

                db.stockItems() shouldContainExactly listOf(StockItemModel(ProductId(MUG), Quantity.ZERO, Quantity.ZERO))
                db.processed() shouldContainExactly listOf(consumer to "product-published:$MUG")
            }
        }

        test("같은 이벤트가 다시 오면 재고 행도 멱등 기록도 그대로다") {
            TestDatabase.migrated("inventory").use { db ->
                db.handler().createStockItem(command(MUG))

                db.handler().createStockItem(command(MUG))

                db.stockItems() shouldContainExactly listOf(StockItemModel(ProductId(MUG), Quantity.ZERO, Quantity.ZERO))
                db.processed() shouldContainExactly listOf(consumer to "product-published:$MUG")
            }
        }

        test("수량이 바뀐 뒤 같은 이벤트가 다시 오면 가용 · 예약 수량이 그대로다") {
            TestDatabase.migrated("inventory").use { db ->
                db.handler().createStockItem(command(MUG))
                db.transactions.write {
                    StockItemTable.update({ StockItemTable.productId eq MUG }) {
                        it[availableQuantity] = 7
                        it[reservedQuantity] = 3
                    }
                }

                db.handler().createStockItem(command(MUG))

                db.stockItems() shouldContainExactly listOf(StockItemModel(ProductId(MUG), Quantity(7), Quantity(3)))
                db.processed().size shouldBe 1
            }
        }

        test("재고 행이 이미 있으면 수량을 바꾸지 않고 멱등 기록만 남긴다") {
            TestDatabase.migrated("inventory").use { db ->
                db.insertStockItem(MUG, available = 7, reserved = 3) shouldBe null

                db.handler().createStockItem(command(MUG))

                db.stockItems() shouldContainExactly listOf(StockItemModel(ProductId(MUG), Quantity(7), Quantity(3)))
                db.processed() shouldContainExactly listOf(consumer to "product-published:$MUG")
            }
        }

        test("다른 상품의 이벤트는 재고 행과 멱등 기록을 따로 만든다") {
            TestDatabase.migrated("inventory").use { db ->
                db.handler().createStockItem(command(MUG))
                db.handler().createStockItem(command(PLATE))

                db.stockItems() shouldContainExactly
                    listOf(
                        StockItemModel(ProductId(MUG), Quantity.ZERO, Quantity.ZERO),
                        StockItemModel(ProductId(PLATE), Quantity.ZERO, Quantity.ZERO),
                    )
                db.processed() shouldContainExactly
                    listOf(
                        consumer to "product-published:$MUG",
                        consumer to "product-published:$PLATE",
                    )
            }
        }

        test("재고 행을 쓰지 못하면 멱등 기록도 남지 않고, 다시 받으면 재고 행이 생긴다") {
            TestDatabase.migrated("inventory").use { db ->
                shouldThrow<IllegalStateException> { db.handler(FailingStockItems()).createStockItem(command(MUG)) }

                db.processed().shouldBeEmpty()
                db.stockItems().shouldBeEmpty()

                db.handler().createStockItem(command(MUG))

                db.stockItems() shouldContainExactly listOf(StockItemModel(ProductId(MUG), Quantity.ZERO, Quantity.ZERO))
                db.processed() shouldContainExactly listOf(consumer to "product-published:$MUG")
            }
        }
    })
