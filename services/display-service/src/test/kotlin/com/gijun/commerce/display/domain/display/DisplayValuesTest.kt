package com.gijun.commerce.display.domain.display

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.display.domain.DisplayModelFixtures.CREATED_AT
import com.gijun.commerce.display.domain.DisplayModelFixtures.uuid
import com.gijun.commerce.display.domain.display.service.AdminDisplayCursorCodec
import com.gijun.commerce.display.domain.display.vo.AdminDisplayCursor
import com.gijun.commerce.display.domain.display.vo.DisplayOrder
import com.gijun.commerce.display.domain.display.vo.LinkUrl
import com.gijun.commerce.display.domain.display.vo.PageSize
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionDescription
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionId
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionProducts
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionTitle
import com.gijun.commerce.display.domain.promotion.vo.PromotionId
import com.gijun.commerce.display.domain.promotion.vo.PromotionTitle
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

@DisplayName("전시의 값")
class DisplayValuesTest :
    FunSpec({
        test("제목은 앞뒤 공백을 떼고 1~60자다") {
            PromotionTitle.of("  마우스 주간 ").value shouldBe "마우스 주간"
            ExhibitionTitle.of(" 방송 시작 세트\n").value shouldBe "방송 시작 세트"
            PromotionTitle.of("가".repeat(60)).value.length shouldBe 60
            shouldThrow<IllegalArgumentException> { PromotionTitle.of("   ") }
            shouldThrow<IllegalArgumentException> { PromotionTitle.of("가".repeat(61)) }
            shouldThrow<IllegalArgumentException> { PromotionTitle(" 마우스 주간") }
            shouldThrow<IllegalArgumentException> { ExhibitionTitle.of("") }
            shouldThrow<IllegalArgumentException> { ExhibitionTitle.of("가".repeat(61)) }
        }

        test("기획전 설명은 비어도 되고 500자까지다") {
            ExhibitionDescription.of("  ").value shouldBe ""
            ExhibitionDescription.of(" 마이크부터 조명까지 ").value shouldBe "마이크부터 조명까지"
            ExhibitionDescription.of("가".repeat(500)).value.length shouldBe 500
            shouldThrow<IllegalArgumentException> { ExhibitionDescription.of("가".repeat(501)) }
        }

        test("연결 주소는 http:// · https:// 또는 / 로 시작하고 공백이 없다") {
            LinkUrl("/exhibitions/${uuid(1)}").value shouldBe "/exhibitions/${uuid(1)}"
            LinkUrl("https://example.com/a?b=1").value shouldBe "https://example.com/a?b=1"
            listOf("", "exhibitions/1", "javascript:alert(1)", "/a b", "/a\n", "/" + "a".repeat(2_048)).forEach { bad ->
                shouldThrow<IllegalArgumentException> { LinkUrl(bad) }
            }
        }

        test("노출 순서는 0~999, 페이지 크기는 1~50 이다") {
            DisplayOrder.DEFAULT.value shouldBe 0
            DisplayOrder(999).value shouldBe 999
            shouldThrow<IllegalArgumentException> { DisplayOrder(-1) }
            shouldThrow<IllegalArgumentException> { DisplayOrder(1_000) }
            PageSize.DEFAULT.value shouldBe 20
            PageSize(50).value shouldBe 50
            shouldThrow<IllegalArgumentException> { PageSize(0) }
            shouldThrow<IllegalArgumentException> { PageSize(51) }
        }

        test("행사 · 기획전 ID 는 소문자 UUID 꼴이다") {
            PromotionId(uuid(1)).value shouldBe uuid(1)
            ExhibitionId(uuid(2)).value shouldBe uuid(2)
            listOf("", "promotion-1", uuid(1).uppercase().replace('0', 'A'), uuid(1).dropLast(1)).forEach { bad ->
                shouldThrow<IllegalArgumentException> { PromotionId(bad) }
                shouldThrow<IllegalArgumentException> { ExhibitionId(bad) }
            }
        }

        test("기획전의 상품은 1~20개이고 겹치지 않는다") {
            ExhibitionProducts(listOf(ProductId("P0002"), ProductId("P0001"))).productIds.map { it.value } shouldBe
                listOf("P0002", "P0001")
            ExhibitionProducts((1..20).map { ProductId("P%04d".format(it)) }).size shouldBe 20
            shouldThrow<IllegalArgumentException> { ExhibitionProducts(emptyList()) }
            shouldThrow<IllegalArgumentException> { ExhibitionProducts((1..21).map { ProductId("P%04d".format(it)) }) }
            shouldThrow<IllegalArgumentException> { ExhibitionProducts(listOf(ProductId("P0001"), ProductId("P0001"))) }
        }

        test("관리자 목록의 커서는 싣고 풀면 그대로다") {
            val cursor = AdminDisplayCursor(AdminDisplayCursor.Kind.PROMOTION, CREATED_AT.plusNanos(123_000), uuid(7))

            AdminDisplayCursorCodec.decode(AdminDisplayCursorCodec.encode(cursor), AdminDisplayCursor.Kind.PROMOTION) shouldBe cursor
        }

        test("풀 수 없는 커서 · 다른 목록의 커서는 받지 않는다") {
            val promotion = AdminDisplayCursorCodec.encode(AdminDisplayCursor(AdminDisplayCursor.Kind.PROMOTION, CREATED_AT, uuid(7)))

            shouldThrow<IllegalArgumentException> { AdminDisplayCursorCodec.decode(promotion, AdminDisplayCursor.Kind.EXHIBITION) }
            listOf("", "!!!", "b3BhcXVl", "UFJPTU9USU9OfHh8eQ").forEach { bad ->
                shouldThrow<IllegalArgumentException> { AdminDisplayCursorCodec.decode(bad, AdminDisplayCursor.Kind.PROMOTION) }
            }
        }
    })
