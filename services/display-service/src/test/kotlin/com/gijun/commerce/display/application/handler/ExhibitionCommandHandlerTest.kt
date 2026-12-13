package com.gijun.commerce.display.application.handler

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.display.application.dto.command.CreateExhibitionCommand
import com.gijun.commerce.display.application.dto.command.EndExhibitionCommand
import com.gijun.commerce.display.application.dto.command.PublishExhibitionCommand
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.exception.DisplayPeriodEndedException
import com.gijun.commerce.display.domain.display.vo.DisplayOrder
import com.gijun.commerce.display.domain.display.vo.DisplayPeriod
import com.gijun.commerce.display.domain.exhibition.exception.ExhibitionNotFoundException
import com.gijun.commerce.display.domain.exhibition.exception.InvalidExhibitionStateException
import com.gijun.commerce.display.domain.exhibition.exception.ProductNotDisplayableException
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionDescription
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionId
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionProducts
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionTitle
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.ADMIN
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.CREATED_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.ENDS_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.STARTS_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.id
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.insertExhibition
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.insertProductCopy
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.exhibition.ExhibitionCommandPersistenceAdapter
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.exhibition.ExhibitionProductTable
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.exhibition.ExhibitionTable
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.productcopy.ProductCopyQueryPersistenceAdapter
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.selectAll

@DisplayName("기획전 명령 핸들러")
class ExhibitionCommandHandlerTest :
    FunSpec({
        val during = Instant.parse("2026-12-12T00:00:00Z")
        val actor = UserId("22222222-2222-4222-8222-222222222222")

        fun TestDatabase.handler(now: Instant = during) =
            ExhibitionCommandHandler(
                transactions,
                ExhibitionCommandPersistenceAdapter(),
                ProductCopyQueryPersistenceAdapter(),
                Clock.fixed(now, ZoneOffset.UTC),
            )

        fun create(vararg productIds: String) =
            CreateExhibitionCommand(
                title = ExhibitionTitle("방송 시작 세트"),
                description = ExhibitionDescription("마이크부터 조명까지"),
                period = DisplayPeriod(STARTS_AT, ENDS_AT),
                displayOrder = DisplayOrder(3),
                products = ExhibitionProducts(productIds.map(::ProductId)),
                actorId = actor,
            )

        fun publish(number: Int = 1) = PublishExhibitionCommand(ExhibitionId(id(number)), actor)

        fun end(number: Int = 1) = EndExhibitionCommand(ExhibitionId(id(number)), actor)

        suspend fun TestDatabase.find(exhibitionId: String = id(1)): ResultRow =
            transactions.read { ExhibitionTable.selectAll().where { ExhibitionTable.exhibitionId eq exhibitionId }.single() }

        suspend fun TestDatabase.count(): Long = transactions.read { ExhibitionTable.selectAll().count() }

        suspend fun TestDatabase.products(exhibitionId: String): List<Pair<Int, String>> =
            transactions.read {
                ExhibitionProductTable
                    .selectAll()
                    .where { ExhibitionProductTable.exhibitionId eq exhibitionId }
                    .orderBy(ExhibitionProductTable.position to SortOrder.ASC)
                    .map { it[ExhibitionProductTable.position].toInt() to it[ExhibitionProductTable.productId] }
                    .toList()
            }

        test("사본이 있는 상품으로 만들면 DRAFT 기획전과 상품 자리가 요청의 순서대로 생긴다") {
            TestDatabase.migrated("display").use { db ->
                db.insertProductCopy("P0001", price = 11_000)
                db.insertProductCopy("P0002", price = 22_000)
                db.insertProductCopy("P0003", price = 33_000)

                val result = db.handler().createExhibition(create("P0003", "P0001"))

                result.status shouldBe DisplayStatus.DRAFT
                result.visible shouldBe false
                result.productCount shouldBe 2
                result.products.map { it.productId.value to it.price.value } shouldContainExactly
                    listOf("P0003" to 33_000L, "P0001" to 11_000L)
                val row = db.find(result.exhibitionId.value)
                row[ExhibitionTable.title] shouldBe "방송 시작 세트"
                row[ExhibitionTable.description] shouldBe "마이크부터 조명까지"
                row[ExhibitionTable.startsAt] shouldBe STARTS_AT
                row[ExhibitionTable.endsAt] shouldBe ENDS_AT
                row[ExhibitionTable.displayOrder] shouldBe 3.toShort()
                row[ExhibitionTable.status] shouldBe DisplayStatus.DRAFT
                row[ExhibitionTable.createdAt] shouldBe during
                row[ExhibitionTable.createdBy] shouldBe actor.value
                row[ExhibitionTable.updatedAt] shouldBe during
                row[ExhibitionTable.updatedBy] shouldBe actor.value
                db.products(result.exhibitionId.value) shouldContainExactly listOf(1 to "P0003", 2 to "P0001")
            }
        }

        test("사본이 없는 상품이 하나라도 있으면 거절하고 아무것도 만들지 않는다") {
            TestDatabase.migrated("display").use { db ->
                db.insertProductCopy("P0001")

                val failure = shouldThrow<ProductNotDisplayableException> { db.handler().createExhibition(create("P0001", "P0009")) }

                failure.message.orEmpty() shouldContain "P0009"
                db.count() shouldBe 0
                db.transactions.read { ExhibitionProductTable.selectAll().count() } shouldBe 0
            }
        }

        test("기간 안에 공개하면 PUBLISHED 이고 노출 중이며 상품은 그대로다") {
            TestDatabase.migrated("display").use { db ->
                db.insertExhibition(productIds = listOf("P0002", "P0001"))

                val result = db.handler().publishExhibition(publish())

                result.status shouldBe DisplayStatus.PUBLISHED
                result.visible shouldBe true
                result.productCount shouldBe 2
                val row = db.find()
                row[ExhibitionTable.status] shouldBe DisplayStatus.PUBLISHED
                row[ExhibitionTable.publishedAt] shouldBe during
                row[ExhibitionTable.updatedAt] shouldBe during
                row[ExhibitionTable.updatedBy] shouldBe actor.value
                row[ExhibitionTable.createdBy] shouldBe ADMIN
                db.products(id(1)) shouldContainExactly listOf(1 to "P0002", 2 to "P0001")
            }
        }

        test("초안이 아닌 기획전 · 끝 시각이 지난 기획전은 공개하지 못하고 행은 그대로다") {
            TestDatabase.migrated("display").use { db ->
                db.insertExhibition(exhibitionId = id(1), status = DisplayStatus.PUBLISHED, productIds = listOf("P0001"))
                db.insertExhibition(exhibitionId = id(2), status = DisplayStatus.ENDED, productIds = listOf("P0002"))
                db.insertExhibition(exhibitionId = id(3), productIds = listOf("P0003"))

                shouldThrow<InvalidExhibitionStateException> { db.handler().publishExhibition(publish(1)) }
                shouldThrow<InvalidExhibitionStateException> { db.handler().publishExhibition(publish(2)) }
                shouldThrow<DisplayPeriodEndedException> { db.handler(now = ENDS_AT).publishExhibition(publish(3)) }
                db.find(id(1))[ExhibitionTable.updatedAt] shouldBe CREATED_AT
                db.find(id(3))[ExhibitionTable.status] shouldBe DisplayStatus.DRAFT
            }
        }

        test("없는 기획전을 공개 · 종료하면 찾을 수 없다고 한다") {
            TestDatabase.migrated("display").use { db ->
                shouldThrow<ExhibitionNotFoundException> { db.handler().publishExhibition(publish(7)) }
                shouldThrow<ExhibitionNotFoundException> { db.handler().endExhibition(end(7)) }
            }
        }

        test("공개된 기획전 · 초안을 종료하면 ENDED 이고, 이미 종료된 것은 고치지 않고 그대로 돌려준다") {
            TestDatabase.migrated("display").use { db ->
                db.insertExhibition(exhibitionId = id(1), status = DisplayStatus.PUBLISHED, productIds = listOf("P0001"))
                db.insertExhibition(exhibitionId = id(2), productIds = listOf("P0002"))
                db.insertExhibition(exhibitionId = id(3), status = DisplayStatus.ENDED, productIds = listOf("P0003"))

                db.handler().endExhibition(end(1)).status shouldBe DisplayStatus.ENDED
                db.handler().endExhibition(end(2)).status shouldBe DisplayStatus.ENDED
                db.handler().endExhibition(end(3)).endedAt shouldBe CREATED_AT

                db.find(id(1))[ExhibitionTable.publishedAt] shouldBe CREATED_AT
                db.find(id(1))[ExhibitionTable.endedAt] shouldBe during
                db.find(id(2))[ExhibitionTable.publishedAt] shouldBe null
                db.find(id(2))[ExhibitionTable.endedAt] shouldBe during
                db.find(id(3))[ExhibitionTable.updatedAt] shouldBe CREATED_AT
                db.find(id(3))[ExhibitionTable.updatedBy] shouldBe ADMIN
            }
        }
    })
