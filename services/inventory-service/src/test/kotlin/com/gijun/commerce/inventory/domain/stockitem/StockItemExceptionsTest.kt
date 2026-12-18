package com.gijun.commerce.inventory.domain.stockitem

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.inventory.domain.stockitem.exception.IdempotencyKeyReusedException
import com.gijun.commerce.inventory.domain.stockitem.exception.ProductNotFoundException
import com.gijun.commerce.inventory.shared.domain.exception.InventoryErrorCode
import com.gijun.commerce.kernel.exception.NotFoundException
import com.gijun.commerce.kernel.exception.UnprocessableException
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf

@DisplayName("재고 예외")
class StockItemExceptionsTest :
    FunSpec({
        test("재고 행이 없는 상품은 404 갈래의 PRODUCT_NOT_FOUND 이고 상품 번호를 알린다") {
            val exception = ProductNotFoundException(ProductId("P0001"))

            exception.shouldBeInstanceOf<NotFoundException>()
            exception.errorCode shouldBe InventoryErrorCode.PRODUCT_NOT_FOUND
            exception.errorCode.code shouldBe "PRODUCT_NOT_FOUND"
            exception.message shouldContain "productId=P0001"
        }

        test("다른 수량으로 다시 쓴 멱등 키는 422 갈래의 IDEMPOTENCY_KEY_REUSED 이고 상품 번호를 알린다") {
            val exception = IdempotencyKeyReusedException(ProductId("P0001"))

            exception.shouldBeInstanceOf<UnprocessableException>()
            exception.errorCode shouldBe InventoryErrorCode.IDEMPOTENCY_KEY_REUSED
            exception.errorCode.code shouldBe "IDEMPOTENCY_KEY_REUSED"
            exception.message shouldContain "productId=P0001"
        }
    })
