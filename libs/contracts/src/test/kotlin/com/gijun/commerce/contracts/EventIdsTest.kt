package com.gijun.commerce.contracts

import com.gijun.commerce.contracts.vo.ProductId
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe

@DisplayName("eventId 규칙")
class EventIdsTest :
    FunSpec({
        test("상품 공개의 eventId 는 F001 §7 의 규칙과 같다") {
            EventIds.productPublished(ProductId("P0001")) shouldBe "product-published:P0001"
        }

        test("가장 긴 상품 ID 로 만들어도 eventId 는 64자 이하다") {
            val eventId = EventIds.productPublished(ProductId("P999999999"))

            eventId shouldBe "product-published:P999999999"
            eventId.length shouldBeLessThanOrEqual 64
        }

        test("같은 상품 ID 로 만들면 eventId 는 같다") {
            EventIds.productPublished(ProductId("P0001")) shouldBe EventIds.productPublished(ProductId("P0001"))
        }
    })
