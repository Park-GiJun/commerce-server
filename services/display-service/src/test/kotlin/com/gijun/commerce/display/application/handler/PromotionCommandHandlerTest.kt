package com.gijun.commerce.display.application.handler

import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.display.application.dto.command.CreatePromotionCommand
import com.gijun.commerce.display.application.dto.command.EndPromotionCommand
import com.gijun.commerce.display.application.dto.command.PublishPromotionCommand
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.exception.DisplayPeriodEndedException
import com.gijun.commerce.display.domain.display.vo.DisplayOrder
import com.gijun.commerce.display.domain.display.vo.DisplayPeriod
import com.gijun.commerce.display.domain.display.vo.LinkUrl
import com.gijun.commerce.display.domain.promotion.enums.PromotionPlacement
import com.gijun.commerce.display.domain.promotion.exception.InvalidPromotionStateException
import com.gijun.commerce.display.domain.promotion.exception.PromotionNotFoundException
import com.gijun.commerce.display.domain.promotion.vo.PromotionId
import com.gijun.commerce.display.domain.promotion.vo.PromotionTitle
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.ADMIN
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.CREATED_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.ENDS_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.STARTS_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.id
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.insertPromotion
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.promotion.PromotionCommandPersistenceAdapter
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.promotion.PromotionTable
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.selectAll

@DisplayName("행사 명령 핸들러")
class PromotionCommandHandlerTest :
    FunSpec({
        val during = Instant.parse("2026-12-12T00:00:00Z")
        val actor = UserId("22222222-2222-4222-8222-222222222222")

        fun TestDatabase.handler(now: Instant = during) =
            PromotionCommandHandler(transactions, PromotionCommandPersistenceAdapter(), Clock.fixed(now, ZoneOffset.UTC))

        fun create(placement: PromotionPlacement = PromotionPlacement.BANNER) =
            CreatePromotionCommand(
                placement = placement,
                title = PromotionTitle("방송 시작 세트"),
                imageUrl = ImageUrl("/images/banners/stream.webp"),
                linkUrl = LinkUrl("/exhibitions/${id(9)}"),
                period = DisplayPeriod(STARTS_AT, ENDS_AT),
                displayOrder = DisplayOrder(3),
                actorId = actor,
            )

        fun publish(number: Int = 1) = PublishPromotionCommand(PromotionId(id(number)), actor)

        fun end(number: Int = 1) = EndPromotionCommand(PromotionId(id(number)), actor)

        suspend fun TestDatabase.find(promotionId: String = id(1)): ResultRow =
            transactions.read { PromotionTable.selectAll().where { PromotionTable.promotionId eq promotionId }.single() }

        suspend fun TestDatabase.count(): Long = transactions.read { PromotionTable.selectAll().count() }

        test("만들면 DRAFT 행이 생기고 만든 · 고친 시각과 사람은 Clock 과 명령의 것이며 노출 중이 아니다") {
            TestDatabase.migrated("display").use { db ->
                val result = db.handler().createPromotion(create())

                result.status shouldBe DisplayStatus.DRAFT
                result.visible shouldBe false
                result.createdAt shouldBe during
                val row = db.find(result.promotionId.value)
                row[PromotionTable.placement] shouldBe PromotionPlacement.BANNER
                row[PromotionTable.title] shouldBe "방송 시작 세트"
                row[PromotionTable.imageUrl] shouldBe "/images/banners/stream.webp"
                row[PromotionTable.linkUrl] shouldBe "/exhibitions/${id(9)}"
                row[PromotionTable.startsAt] shouldBe STARTS_AT
                row[PromotionTable.endsAt] shouldBe ENDS_AT
                row[PromotionTable.displayOrder] shouldBe 3.toShort()
                row[PromotionTable.status] shouldBe DisplayStatus.DRAFT
                row[PromotionTable.createdAt] shouldBe during
                row[PromotionTable.createdBy] shouldBe actor.value
                row[PromotionTable.updatedAt] shouldBe during
                row[PromotionTable.updatedBy] shouldBe actor.value
                row[PromotionTable.publishedAt] shouldBe null
                row[PromotionTable.endedAt] shouldBe null
            }
        }

        test("같은 생성 요청을 두 번 보내면 ID 가 다른 초안이 둘 생긴다") {
            TestDatabase.migrated("display").use { db ->
                val first = db.handler().createPromotion(create())
                val second = db.handler().createPromotion(create())

                (first.promotionId == second.promotionId) shouldBe false
                db.count() shouldBe 2
            }
        }

        test("기간 안에 공개하면 PUBLISHED 이고 노출 중이며 공개 시각 · 고친 사람이 적힌다") {
            TestDatabase.migrated("display").use { db ->
                db.insertPromotion()

                val result = db.handler().publishPromotion(publish())

                result.status shouldBe DisplayStatus.PUBLISHED
                result.visible shouldBe true
                result.publishedAt shouldBe during
                val row = db.find()
                row[PromotionTable.status] shouldBe DisplayStatus.PUBLISHED
                row[PromotionTable.publishedAt] shouldBe during
                row[PromotionTable.updatedAt] shouldBe during
                row[PromotionTable.updatedBy] shouldBe actor.value
                row[PromotionTable.createdAt] shouldBe CREATED_AT
                row[PromotionTable.createdBy] shouldBe ADMIN
            }
        }

        test("시작 전에 공개하면 PUBLISHED 이지만 아직 노출 중이 아니다") {
            TestDatabase.migrated("display").use { db ->
                db.insertPromotion()

                val result = db.handler(now = STARTS_AT.minusSeconds(1)).publishPromotion(publish())

                result.status shouldBe DisplayStatus.PUBLISHED
                result.visible shouldBe false
            }
        }

        test("초안이 아닌 행사를 공개하면 거절하고 행은 그대로다") {
            TestDatabase.migrated("display").use { db ->
                db.insertPromotion(promotionId = id(1), status = DisplayStatus.PUBLISHED)
                db.insertPromotion(promotionId = id(2), status = DisplayStatus.ENDED)

                shouldThrow<InvalidPromotionStateException> { db.handler().publishPromotion(publish(1)) }
                shouldThrow<InvalidPromotionStateException> { db.handler().publishPromotion(publish(2)) }
                db.find(id(1))[PromotionTable.updatedAt] shouldBe CREATED_AT
                db.find(id(2))[PromotionTable.status] shouldBe DisplayStatus.ENDED
            }
        }

        test("끝 시각이 지난 행사를 공개하면 거절하고 DRAFT 로 남는다") {
            TestDatabase.migrated("display").use { db ->
                db.insertPromotion()

                shouldThrow<DisplayPeriodEndedException> { db.handler(now = ENDS_AT).publishPromotion(publish()) }
                db.find()[PromotionTable.status] shouldBe DisplayStatus.DRAFT
            }
        }

        test("없는 행사를 공개 · 종료하면 찾을 수 없다고 한다") {
            TestDatabase.migrated("display").use { db ->
                shouldThrow<PromotionNotFoundException> { db.handler().publishPromotion(publish(7)) }
                shouldThrow<PromotionNotFoundException> { db.handler().endPromotion(end(7)) }
            }
        }

        test("공개된 행사를 종료하면 ENDED 이고 공개 시각은 남는다") {
            TestDatabase.migrated("display").use { db ->
                db.insertPromotion(status = DisplayStatus.PUBLISHED)

                val result = db.handler().endPromotion(end())

                result.status shouldBe DisplayStatus.ENDED
                result.visible shouldBe false
                val row = db.find()
                row[PromotionTable.status] shouldBe DisplayStatus.ENDED
                row[PromotionTable.publishedAt] shouldBe CREATED_AT
                row[PromotionTable.endedAt] shouldBe during
                row[PromotionTable.updatedAt] shouldBe during
                row[PromotionTable.updatedBy] shouldBe actor.value
            }
        }

        test("초안을 종료하면 공개 시각 없이 ENDED 다") {
            TestDatabase.migrated("display").use { db ->
                db.insertPromotion()

                db.handler().endPromotion(end()).status shouldBe DisplayStatus.ENDED

                val row = db.find()
                row[PromotionTable.publishedAt] shouldBe null
                row[PromotionTable.endedAt] shouldBe during
            }
        }

        test("이미 종료된 행사를 종료하면 그대로 돌려주고 행을 고치지 않는다") {
            TestDatabase.migrated("display").use { db ->
                db.insertPromotion(status = DisplayStatus.ENDED)

                val result = db.handler().endPromotion(end())

                result.status shouldBe DisplayStatus.ENDED
                result.endedAt shouldBe CREATED_AT
                val row = db.find()
                row[PromotionTable.endedAt] shouldBe CREATED_AT
                row[PromotionTable.updatedAt] shouldBe CREATED_AT
                row[PromotionTable.updatedBy] shouldBe ADMIN
            }
        }
    })
