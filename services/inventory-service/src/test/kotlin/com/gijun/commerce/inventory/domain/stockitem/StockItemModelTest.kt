package com.gijun.commerce.inventory.domain.stockitem

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.Quantity
import com.gijun.commerce.inventory.domain.stockitem.model.StockItemModel
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.long
import io.kotest.property.checkAll

@DisplayName("재고")
class StockItemModelTest :
    FunSpec({
        test("새로 만들면 가용 · 예약 수량이 모두 0 이다") {
            val stockItem = StockItemModel.create(ProductId("P0001"))

            stockItem.productId shouldBe ProductId("P0001")
            stockItem.availableQuantity shouldBe Quantity.ZERO
            stockItem.reservedQuantity shouldBe Quantity.ZERO
        }

        test("같은 상품으로 새로 만든 재고는 서로 같다") {
            StockItemModel.create(ProductId("P0001")) shouldBe StockItemModel.create(ProductId("P0001"))
        }

        test("입고하면 가용 수량이 그만큼 늘고 예약 수량과 상품은 그대로다") {
            val stockItem = StockItemModel(ProductId("P0001"), Quantity(7), Quantity(3))

            stockItem.receive(Quantity(5)) shouldBe StockItemModel(ProductId("P0001"), Quantity(12), Quantity(3))
        }

        test("입고해도 원래 재고는 바뀌지 않는다") {
            val stockItem = StockItemModel(ProductId("P0001"), Quantity(7), Quantity(3))

            stockItem.receive(Quantity(5))

            stockItem shouldBe StockItemModel(ProductId("P0001"), Quantity(7), Quantity(3))
        }

        test("새로 만든 재고에 한 개를 입고하면 가용 수량이 1 이다") {
            StockItemModel.create(ProductId("P0001")).receive(Quantity(1)) shouldBe
                StockItemModel(ProductId("P0001"), Quantity(1), Quantity.ZERO)
        }

        test("수량 0 의 입고는 받지 않는다") {
            val stockItem = StockItemModel(ProductId("P0001"), Quantity(7), Quantity(3))

            shouldThrow<IllegalArgumentException> { stockItem.receive(Quantity.ZERO) }
        }

        test("입고하면 총량이 입고 수량만큼만 는다") {
            val bound = Long.MAX_VALUE / 4
            checkAll(Arb.long(0L..bound), Arb.long(0L..bound), Arb.long(1L..bound)) { available, reserved, received ->
                val before = StockItemModel(ProductId("P0001"), Quantity(available), Quantity(reserved))

                val after = before.receive(Quantity(received))

                after.availableQuantity.value + after.reservedQuantity.value shouldBe available + reserved + received
                after.reservedQuantity shouldBe before.reservedQuantity
            }
        }

        test("가용 수량이 Long 을 넘는 입고는 ArithmeticException 이다") {
            val stockItem = StockItemModel(ProductId("P0001"), Quantity(Long.MAX_VALUE), Quantity.ZERO)

            shouldThrow<ArithmeticException> { stockItem.receive(Quantity(1)) }
        }
    })
