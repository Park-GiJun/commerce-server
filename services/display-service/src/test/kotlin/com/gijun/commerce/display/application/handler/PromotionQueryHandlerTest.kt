package com.gijun.commerce.display.application.handler

import com.gijun.commerce.display.application.dto.query.ListAdminPromotionsQuery
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.vo.PageSize
import com.gijun.commerce.display.domain.promotion.enums.PromotionPlacement
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.CREATED_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.ENDS_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.STARTS_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.id
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.insertPromotion
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.promotion.PromotionQueryPersistenceAdapter
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@DisplayName("행사 조회 핸들러")
class PromotionQueryHandlerTest :
    FunSpec({
        val during = Instant.parse("2026-12-12T00:00:00Z")

        fun TestDatabase.handler(now: Instant = during) =
            PromotionQueryHandler(transactions, PromotionQueryPersistenceAdapter(), Clock.fixed(now, ZoneOffset.UTC))

        suspend fun TestDatabase.banner(
            number: Int,
            displayOrder: Int = 0,
            startsAt: Instant = STARTS_AT,
            endsAt: Instant = ENDS_AT,
            status: DisplayStatus = DisplayStatus.PUBLISHED,
            createdAt: Instant = CREATED_AT,
        ) = insertPromotion(
            promotionId = id(number),
            displayOrder = displayOrder,
            startsAt = startsAt,
            endsAt = endsAt,
            status = status,
            createdAt = createdAt,
        )

        suspend fun TestDatabase.strip(
            number: Int,
            displayOrder: Int = 0,
            status: DisplayStatus = DisplayStatus.PUBLISHED,
        ) = insertPromotion(
            promotionId = id(number),
            placement = PromotionPlacement.STRIP,
            imageUrl = null,
            title = "띠 $number",
            displayOrder = displayOrder,
            status = status,
        )

        test("행사가 없으면 띠는 없고 배너는 비어 있다") {
            TestDatabase.migrated("display").use { db ->
                val result = db.handler().getVisiblePromotions()

                result.strip shouldBe null
                result.banners.shouldBeEmpty()
            }
        }

        test("배너는 노출 순서, 늦게 시작한 것, ID 순으로 나온다") {
            TestDatabase.migrated("display").use { db ->
                db.banner(1, displayOrder = 2)
                db.banner(2, displayOrder = 1)
                db.banner(3, displayOrder = 1, startsAt = STARTS_AT.plusSeconds(3_600))
                db.banner(4, displayOrder = 1)

                db
                    .handler()
                    .getVisiblePromotions()
                    .banners
                    .map { it.promotionId.value } shouldContainExactly
                    listOf(id(3), id(2), id(4), id(1))
            }
        }

        test("배너는 다섯까지, 띠는 맨 앞 하나만 나온다") {
            TestDatabase.migrated("display").use { db ->
                (1..7).forEach { db.banner(it, displayOrder = it) }
                db.strip(11, displayOrder = 5)
                db.strip(12, displayOrder = 1)

                val result = db.handler().getVisiblePromotions()

                result.banners.map { it.promotionId.value } shouldContainExactly (1..5).map(::id)
                result.strip?.promotionId?.value shouldBe id(12)
                result.strip?.title?.value shouldBe "띠 12"
                result.strip?.imageUrl shouldBe null
            }
        }

        test("초안 · 종료된 것 · 기간 밖의 것은 나오지 않는다") {
            TestDatabase.migrated("display").use { db ->
                db.banner(1, status = DisplayStatus.DRAFT)
                db.banner(2, status = DisplayStatus.ENDED)
                db.banner(3, startsAt = during.plusSeconds(1))
                db.banner(4, startsAt = STARTS_AT, endsAt = during)
                db.banner(5, startsAt = during)
                db.strip(11, status = DisplayStatus.DRAFT)

                val result = db.handler().getVisiblePromotions()

                result.banners.map { it.promotionId.value } shouldContainExactly listOf(id(5))
                result.strip shouldBe null
            }
        }

        test("같은 행사가 시각에 따라 시작 시각부터 끝 시각 직전까지만 나온다") {
            TestDatabase.migrated("display").use { db ->
                db.banner(1)

                db
                    .handler(STARTS_AT.minusMillis(1))
                    .getVisiblePromotions()
                    .banners.size shouldBe 0
                db
                    .handler(STARTS_AT)
                    .getVisiblePromotions()
                    .banners.size shouldBe 1
                db
                    .handler(ENDS_AT.minusMillis(1))
                    .getVisiblePromotions()
                    .banners.size shouldBe 1
                db
                    .handler(ENDS_AT)
                    .getVisiblePromotions()
                    .banners.size shouldBe 0
            }
        }

        test("관리자 목록은 상태와 상관없이 늦게 만든 것부터 나오고 노출 여부를 함께 준다") {
            TestDatabase.migrated("display").use { db ->
                db.banner(1, status = DisplayStatus.DRAFT, createdAt = CREATED_AT)
                db.banner(2, status = DisplayStatus.PUBLISHED, createdAt = CREATED_AT.plusSeconds(1))
                db.banner(3, status = DisplayStatus.ENDED, createdAt = CREATED_AT.plusSeconds(2))
                db.banner(4, status = DisplayStatus.PUBLISHED, createdAt = CREATED_AT.plusSeconds(3), startsAt = during.plusSeconds(1))

                val page = db.handler().listAdminPromotions(ListAdminPromotionsQuery())

                page.items.map { it.promotionId.value } shouldContainExactly listOf(id(4), id(3), id(2), id(1))
                page.items.map { it.visible } shouldContainExactly listOf(false, false, true, false)
                page.items.map { it.status } shouldContainExactly
                    listOf(DisplayStatus.PUBLISHED, DisplayStatus.ENDED, DisplayStatus.PUBLISHED, DisplayStatus.DRAFT)
                page.nextCursor shouldBe null
            }
        }

        test("관리자 목록을 상태로 거른다") {
            TestDatabase.migrated("display").use { db ->
                db.banner(1, status = DisplayStatus.DRAFT)
                db.banner(2, status = DisplayStatus.PUBLISHED)
                db.banner(3, status = DisplayStatus.DRAFT)

                db
                    .handler()
                    .listAdminPromotions(ListAdminPromotionsQuery(status = DisplayStatus.DRAFT))
                    .items
                    .map { it.promotionId.value } shouldContainExactly listOf(id(3), id(1))
            }
        }

        test("관리자 목록의 페이지는 커서로 이어지고 겹치거나 빠지지 않는다. 만든 시각이 같으면 ID 가 큰 것이 먼저다") {
            TestDatabase.migrated("display").use { db ->
                db.banner(1, createdAt = CREATED_AT)
                db.banner(2, createdAt = CREATED_AT)
                db.banner(3, createdAt = CREATED_AT.plusSeconds(1))
                db.banner(4, createdAt = CREATED_AT.plusSeconds(1))
                db.banner(5, createdAt = CREATED_AT.plusSeconds(2))
                val handler = db.handler()

                val first = handler.listAdminPromotions(ListAdminPromotionsQuery(size = PageSize(2)))
                val second = handler.listAdminPromotions(ListAdminPromotionsQuery(size = PageSize(2), cursor = first.nextCursor))
                val third = handler.listAdminPromotions(ListAdminPromotionsQuery(size = PageSize(2), cursor = second.nextCursor))

                first.items.map { it.promotionId.value } shouldContainExactly listOf(id(5), id(4))
                second.items.map { it.promotionId.value } shouldContainExactly listOf(id(3), id(2))
                third.items.map { it.promotionId.value } shouldContainExactly listOf(id(1))
                third.nextCursor shouldBe null
            }
        }
    })
