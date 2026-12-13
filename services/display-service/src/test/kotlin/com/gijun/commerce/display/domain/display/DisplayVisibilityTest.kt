package com.gijun.commerce.display.domain.display

import com.gijun.commerce.display.domain.DisplayModelFixtures.ENDS_AT
import com.gijun.commerce.display.domain.DisplayModelFixtures.PERIOD
import com.gijun.commerce.display.domain.DisplayModelFixtures.STARTS_AT
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.service.DisplayVisibility
import com.gijun.commerce.display.domain.display.vo.DisplayPeriod
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.enum
import io.kotest.property.arbitrary.long
import io.kotest.property.checkAll

@DisplayName("노출 판정")
class DisplayVisibilityTest :
    FunSpec({
        test("PUBLISHED 이고 시작 <= 지금 < 끝이면 노출 중이다") {
            DisplayVisibility.isVisible(DisplayStatus.PUBLISHED, PERIOD, STARTS_AT) shouldBe true
            DisplayVisibility.isVisible(DisplayStatus.PUBLISHED, PERIOD, ENDS_AT.minusMillis(1)) shouldBe true
            DisplayVisibility.isVisible(DisplayStatus.PUBLISHED, PERIOD, STARTS_AT.minusMillis(1)) shouldBe false
            DisplayVisibility.isVisible(DisplayStatus.PUBLISHED, PERIOD, ENDS_AT) shouldBe false
        }

        test("어느 시각 · 상태에서도 노출 여부는 PUBLISHED 이면서 기간 안인지와 같다") {
            val around = Arb.long(-86_400L * 30, 86_400L * 30)
            checkAll(Arb.enum<DisplayStatus>(), around) { status, offset ->
                val now = STARTS_AT.plusSeconds(offset)
                val inPeriod = !now.isBefore(STARTS_AT) && now.isBefore(ENDS_AT)
                DisplayVisibility.isVisible(status, PERIOD, now) shouldBe (status == DisplayStatus.PUBLISHED && inPeriod)
            }
        }

        test("기간은 끝 시각부터 지난 것이다") {
            PERIOD.isOver(ENDS_AT.minusMillis(1)) shouldBe false
            PERIOD.isOver(ENDS_AT) shouldBe true
            PERIOD.isOver(STARTS_AT.minusSeconds(1)) shouldBe false
        }

        test("시작이 끝보다 앞이 아닌 기간은 만들 수 없다") {
            shouldThrow<IllegalArgumentException> { DisplayPeriod(ENDS_AT, ENDS_AT) }
            shouldThrow<IllegalArgumentException> { DisplayPeriod(ENDS_AT, STARTS_AT) }
        }
    })
