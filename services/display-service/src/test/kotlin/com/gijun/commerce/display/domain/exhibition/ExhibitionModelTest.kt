package com.gijun.commerce.display.domain.exhibition

import com.gijun.commerce.display.domain.DisplayModelFixtures.ACTOR
import com.gijun.commerce.display.domain.DisplayModelFixtures.CREATED_AT
import com.gijun.commerce.display.domain.DisplayModelFixtures.DURING
import com.gijun.commerce.display.domain.DisplayModelFixtures.ENDS_AT
import com.gijun.commerce.display.domain.DisplayModelFixtures.OTHER
import com.gijun.commerce.display.domain.DisplayModelFixtures.STARTS_AT
import com.gijun.commerce.display.domain.DisplayModelFixtures.draftExhibition
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.exception.DisplayPeriodEndedException
import com.gijun.commerce.display.domain.exhibition.exception.InvalidExhibitionStateException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

@DisplayName("기획전 모델")
class ExhibitionModelTest :
    FunSpec({
        test("만든 기획전은 DRAFT 이고 상품의 순서를 지키며 노출 중이 아니다") {
            val exhibition = draftExhibition(productIds = listOf("P0007", "P0002", "P0005"))

            exhibition.status shouldBe DisplayStatus.DRAFT
            exhibition.products.productIds.map { it.value } shouldBe listOf("P0007", "P0002", "P0005")
            exhibition.createdAt shouldBe CREATED_AT
            exhibition.updatedBy shouldBe ACTOR
            exhibition.publishedAt shouldBe null
            exhibition.isVisible(DURING) shouldBe false
        }

        test("초안을 공개하면 PUBLISHED 이고 기간 안에서만 노출 중이다") {
            val published = draftExhibition().publish(CREATED_AT.plusSeconds(60), OTHER)

            published.status shouldBe DisplayStatus.PUBLISHED
            published.publishedAt shouldBe CREATED_AT.plusSeconds(60)
            published.updatedBy shouldBe OTHER
            published.isVisible(STARTS_AT.minusSeconds(1)) shouldBe false
            published.isVisible(DURING) shouldBe true
            published.isVisible(ENDS_AT) shouldBe false
        }

        test("초안이 아닌 기획전은 공개할 수 없다") {
            val published = draftExhibition().publish(DURING, ACTOR)

            shouldThrow<InvalidExhibitionStateException> { published.publish(DURING, ACTOR) }
            shouldThrow<InvalidExhibitionStateException> { published.end(DURING, ACTOR).publish(DURING, ACTOR) }
        }

        test("끝 시각이 지난 기획전은 공개할 수 없다") {
            shouldThrow<DisplayPeriodEndedException> { draftExhibition().publish(ENDS_AT, ACTOR) }
        }

        test("종료하면 ENDED 이고, 초안은 공개 시각 없이 끝나며, 다시 종료하면 그대로다") {
            val ended = draftExhibition().publish(STARTS_AT, ACTOR).end(DURING, OTHER)

            ended.status shouldBe DisplayStatus.ENDED
            ended.publishedAt shouldBe STARTS_AT
            ended.endedAt shouldBe DURING
            ended.updatedBy shouldBe OTHER
            ended.isVisible(DURING) shouldBe false
            draftExhibition().end(DURING, ACTOR).publishedAt shouldBe null
            ended.end(DURING.plusSeconds(60), ACTOR) shouldBe ended
        }
    })
