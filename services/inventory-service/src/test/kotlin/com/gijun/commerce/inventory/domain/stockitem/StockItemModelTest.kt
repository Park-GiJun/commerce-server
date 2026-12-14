package com.gijun.commerce.inventory.domain.stockitem

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.Quantity
import com.gijun.commerce.inventory.domain.stockitem.model.StockItemModel
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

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
    })
