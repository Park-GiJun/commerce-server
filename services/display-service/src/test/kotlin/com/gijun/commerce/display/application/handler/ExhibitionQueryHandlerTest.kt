package com.gijun.commerce.display.application.handler

import com.gijun.commerce.display.application.dto.query.GetAdminExhibitionQuery
import com.gijun.commerce.display.application.dto.query.GetExhibitionQuery
import com.gijun.commerce.display.application.dto.query.ListAdminExhibitionsQuery
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.vo.PageSize
import com.gijun.commerce.display.domain.exhibition.exception.ExhibitionNotFoundException
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionId
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.CREATED_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.ENDS_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.STARTS_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.id
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.insertExhibition
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.insertProductCopy
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.exhibition.ExhibitionQueryPersistenceAdapter
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.productcopy.ProductCopyQueryPersistenceAdapter
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@DisplayName("기획전 조회 핸들러")
class ExhibitionQueryHandlerTest :
    FunSpec({
        val during = Instant.parse("2026-12-12T00:00:00Z")
        val six = (1..6).map { "P%04d".format(it) }

        fun TestDatabase.handler(now: Instant = during) =
            ExhibitionQueryHandler(
                transactions,
                ExhibitionQueryPersistenceAdapter(),
                ProductCopyQueryPersistenceAdapter(),
                Clock.fixed(now, ZoneOffset.UTC),
            )

        suspend fun TestDatabase.copies() = (1..9).forEach { insertProductCopy("P%04d".format(it), price = it * 1_000L) }

        suspend fun TestDatabase.exhibition(
            number: Int,
            productIds: List<String> = listOf("P000$number"),
            displayOrder: Int = 0,
            startsAt: Instant = STARTS_AT,
            endsAt: Instant = ENDS_AT,
            status: DisplayStatus = DisplayStatus.PUBLISHED,
            createdAt: Instant = CREATED_AT,
        ) = insertExhibition(
            exhibitionId = id(number),
            title = "기획전 $number",
            productIds = productIds,
            displayOrder = displayOrder,
            startsAt = startsAt,
            endsAt = endsAt,
            status = status,
            createdAt = createdAt,
        )

        fun get(number: Int) = GetExhibitionQuery(ExhibitionId(id(number)))

        test("노출 중인 기획전이 없으면 빈 목록이다") {
            TestDatabase.migrated("display").use { db ->
                db.handler().getVisibleExhibitions().shouldBeEmpty()
            }
        }

        test("노출 중인 기획전은 노출 순서, 늦게 시작한 것, ID 순으로 다섯까지 나온다") {
            TestDatabase.migrated("display").use { db ->
                db.copies()
                db.exhibition(1, displayOrder = 2)
                db.exhibition(2, displayOrder = 1)
                db.exhibition(3, displayOrder = 1, startsAt = STARTS_AT.plusSeconds(3_600))
                db.exhibition(4, displayOrder = 1)
                db.exhibition(5, displayOrder = 3)
                db.exhibition(6, displayOrder = 4)
                db.exhibition(7, status = DisplayStatus.DRAFT)
                db.exhibition(8, status = DisplayStatus.ENDED)
                db.exhibition(9, startsAt = during.plusSeconds(1))

                db.handler().getVisibleExhibitions().map { it.exhibitionId.value } shouldContainExactly
                    listOf(id(3), id(2), id(4), id(1), id(5))
            }
        }

        test("목록의 기획전은 앞 상품 네 개를 자리 순으로 사본의 값과 함께 싣는다") {
            TestDatabase.migrated("display").use { db ->
                db.copies()
                db.exhibition(1, productIds = six.reversed())
                db.exhibition(2, productIds = listOf("P0009", "P0001"), displayOrder = 1)

                val result = db.handler().getVisibleExhibitions()

                result[0].title.value shouldBe "기획전 1"
                result[0].description.value shouldBe "마이크부터 조명까지"
                result[0].period.startsAt shouldBe STARTS_AT
                result[0].products.map { it.productId.value } shouldContainExactly listOf("P0006", "P0005", "P0004", "P0003")
                result[0].products.map { it.price.value } shouldContainExactly listOf(6_000L, 5_000L, 4_000L, 3_000L)
                result[0].products.first().name shouldBe "상품 P0006"
                result[0]
                    .products
                    .first()
                    .categoryId
                    ?.value shouldBe "C0003"
                result[1].products.map { it.productId.value } shouldContainExactly listOf("P0009", "P0001")
            }
        }

        test("상세는 노출 중인 기획전의 상품을 전부 자리 순으로 준다") {
            TestDatabase.migrated("display").use { db ->
                db.copies()
                db.exhibition(1, productIds = six.reversed())

                val result = db.handler().getExhibition(get(1))

                result.exhibitionId.value shouldBe id(1)
                result.products.map { it.productId.value } shouldContainExactly six.reversed()
            }
        }

        test("노출 중이 아니거나 없는 기획전의 상세는 찾을 수 없다고 한다") {
            TestDatabase.migrated("display").use { db ->
                db.copies()
                db.exhibition(1, status = DisplayStatus.DRAFT)
                db.exhibition(2, status = DisplayStatus.ENDED)
                db.exhibition(3)

                shouldThrow<ExhibitionNotFoundException> { db.handler().getExhibition(get(1)) }
                shouldThrow<ExhibitionNotFoundException> { db.handler().getExhibition(get(2)) }
                shouldThrow<ExhibitionNotFoundException> { db.handler(STARTS_AT.minusMillis(1)).getExhibition(get(3)) }
                shouldThrow<ExhibitionNotFoundException> { db.handler(ENDS_AT).getExhibition(get(3)) }
                shouldThrow<ExhibitionNotFoundException> { db.handler().getExhibition(get(7)) }
                db
                    .handler(STARTS_AT)
                    .getExhibition(get(3))
                    .exhibitionId.value shouldBe id(3)
            }
        }

        test("관리자 상세는 상태와 상관없이 기획전과 상품 전부를 준다") {
            TestDatabase.migrated("display").use { db ->
                db.copies()
                db.exhibition(1, status = DisplayStatus.DRAFT, productIds = six)
                db.exhibition(2, status = DisplayStatus.ENDED)

                val draft = db.handler().getAdminExhibition(GetAdminExhibitionQuery(ExhibitionId(id(1))))

                draft.status shouldBe DisplayStatus.DRAFT
                draft.visible shouldBe false
                draft.productCount shouldBe 6
                draft.products.map { it.productId.value } shouldContainExactly six
                db.handler().getAdminExhibition(GetAdminExhibitionQuery(ExhibitionId(id(2)))).status shouldBe DisplayStatus.ENDED
                shouldThrow<ExhibitionNotFoundException> { db.handler().getAdminExhibition(GetAdminExhibitionQuery(ExhibitionId(id(7)))) }
            }
        }

        test("관리자 목록은 늦게 만든 것부터 상품 수 · 노출 여부와 함께 나오고 상태로 거른다") {
            TestDatabase.migrated("display").use { db ->
                db.exhibition(1, status = DisplayStatus.DRAFT, productIds = six)
                db.exhibition(2, createdAt = CREATED_AT.plusSeconds(1))
                db.exhibition(3, status = DisplayStatus.ENDED, createdAt = CREATED_AT.plusSeconds(2))

                val page = db.handler().listAdminExhibitions(ListAdminExhibitionsQuery())

                page.items.map { it.exhibitionId.value } shouldContainExactly listOf(id(3), id(2), id(1))
                page.items.map { it.productCount } shouldContainExactly listOf(1, 1, 6)
                page.items.map { it.visible } shouldContainExactly listOf(false, true, false)
                page.nextCursor shouldBe null
                db
                    .handler()
                    .listAdminExhibitions(ListAdminExhibitionsQuery(status = DisplayStatus.PUBLISHED))
                    .items
                    .map { it.exhibitionId.value } shouldContainExactly listOf(id(2))
            }
        }

        test("관리자 목록의 페이지는 커서로 이어지고 겹치거나 빠지지 않는다") {
            TestDatabase.migrated("display").use { db ->
                db.exhibition(1, createdAt = CREATED_AT)
                db.exhibition(2, createdAt = CREATED_AT)
                db.exhibition(3, createdAt = CREATED_AT.plusSeconds(1))
                db.exhibition(4, createdAt = CREATED_AT.plusSeconds(2))
                db.exhibition(5, createdAt = CREATED_AT.plusSeconds(2))
                val handler = db.handler()

                val first = handler.listAdminExhibitions(ListAdminExhibitionsQuery(size = PageSize(2)))
                val second = handler.listAdminExhibitions(ListAdminExhibitionsQuery(size = PageSize(2), cursor = first.nextCursor))
                val third = handler.listAdminExhibitions(ListAdminExhibitionsQuery(size = PageSize(2), cursor = second.nextCursor))

                first.items.map { it.exhibitionId.value } shouldContainExactly listOf(id(5), id(4))
                second.items.map { it.exhibitionId.value } shouldContainExactly listOf(id(3), id(2))
                third.items.map { it.exhibitionId.value } shouldContainExactly listOf(id(1))
                third.nextCursor shouldBe null
            }
        }
    })
