package com.gijun.commerce.display.domain.promotion

import com.gijun.commerce.display.domain.DisplayModelFixtures.ACTOR
import com.gijun.commerce.display.domain.DisplayModelFixtures.CREATED_AT
import com.gijun.commerce.display.domain.DisplayModelFixtures.DURING
import com.gijun.commerce.display.domain.DisplayModelFixtures.ENDS_AT
import com.gijun.commerce.display.domain.DisplayModelFixtures.OTHER
import com.gijun.commerce.display.domain.DisplayModelFixtures.STARTS_AT
import com.gijun.commerce.display.domain.DisplayModelFixtures.draftPromotion
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.exception.DisplayPeriodEndedException
import com.gijun.commerce.display.domain.promotion.enums.PromotionPlacement
import com.gijun.commerce.display.domain.promotion.exception.InvalidPromotionStateException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

@DisplayName("행사 모델")
class PromotionModelTest :
    FunSpec({
        test("만든 행사는 DRAFT 이고 만든 · 고친 시각과 사람이 같으며 기간 안이어도 노출 중이 아니다") {
            val promotion = draftPromotion()

            promotion.status shouldBe DisplayStatus.DRAFT
            promotion.createdAt shouldBe CREATED_AT
            promotion.updatedAt shouldBe CREATED_AT
            promotion.createdBy shouldBe ACTOR
            promotion.updatedBy shouldBe ACTOR
            promotion.publishedAt shouldBe null
            promotion.endedAt shouldBe null
            promotion.isVisible(DURING) shouldBe false
        }

        test("이미지 없는 배너는 만들 수 없고 띠는 이미지 없이 만든다") {
            shouldThrow<IllegalArgumentException> { draftPromotion(imageUrl = null) }
            draftPromotion(placement = PromotionPlacement.STRIP, imageUrl = null).imageUrl shouldBe null
        }

        test("초안을 공개하면 PUBLISHED 이고 공개 시각 · 고친 사람이 바뀌며 기간 안에서만 노출 중이다") {
            val published = draftPromotion().publish(CREATED_AT.plusSeconds(60), OTHER)

            published.status shouldBe DisplayStatus.PUBLISHED
            published.publishedAt shouldBe CREATED_AT.plusSeconds(60)
            published.updatedAt shouldBe CREATED_AT.plusSeconds(60)
            published.updatedBy shouldBe OTHER
            published.createdBy shouldBe ACTOR
            published.isVisible(STARTS_AT.minusSeconds(1)) shouldBe false
            published.isVisible(STARTS_AT) shouldBe true
            published.isVisible(ENDS_AT) shouldBe false
        }

        test("초안이 아닌 행사는 공개할 수 없다") {
            val published = draftPromotion().publish(DURING, ACTOR)

            shouldThrow<InvalidPromotionStateException> { published.publish(DURING, ACTOR) }
            shouldThrow<InvalidPromotionStateException> { published.end(DURING, ACTOR).publish(DURING, ACTOR) }
        }

        test("끝 시각이 지난 행사는 공개할 수 없고, 끝 시각 직전에는 공개한다") {
            shouldThrow<DisplayPeriodEndedException> { draftPromotion().publish(ENDS_AT, ACTOR) }
            draftPromotion().publish(ENDS_AT.minusMillis(1), ACTOR).status shouldBe DisplayStatus.PUBLISHED
        }

        test("공개된 행사를 종료하면 ENDED 이고 공개 시각이 남으며 더는 노출 중이 아니다") {
            val ended = draftPromotion().publish(STARTS_AT, ACTOR).end(DURING, OTHER)

            ended.status shouldBe DisplayStatus.ENDED
            ended.publishedAt shouldBe STARTS_AT
            ended.endedAt shouldBe DURING
            ended.updatedAt shouldBe DURING
            ended.updatedBy shouldBe OTHER
            ended.isVisible(DURING) shouldBe false
        }

        test("초안을 종료하면 공개 시각 없이 ENDED 다") {
            val ended = draftPromotion().end(DURING, ACTOR)

            ended.status shouldBe DisplayStatus.ENDED
            ended.publishedAt shouldBe null
            ended.endedAt shouldBe DURING
        }

        test("이미 종료된 행사를 다시 종료하면 그대로다") {
            val ended = draftPromotion().end(DURING, ACTOR)

            ended.end(DURING.plusSeconds(60), OTHER) shouldBe ended
        }
    })
