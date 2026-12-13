package com.gijun.commerce.display.infrastructure.adapter.inbound.web.promotion

import com.gijun.commerce.display.application.dto.query.ListAdminPromotionsQuery
import com.gijun.commerce.display.application.dto.result.AdminPromotionPageResult
import com.gijun.commerce.display.application.dto.result.PromotionResult
import com.gijun.commerce.display.application.dto.result.VisiblePromotionsResult
import com.gijun.commerce.display.application.port.inbound.GetVisiblePromotionsUseCase
import com.gijun.commerce.display.application.port.inbound.ListAdminPromotionsUseCase
import com.gijun.commerce.display.domain.DisplayModelFixtures.ACTOR
import com.gijun.commerce.display.domain.DisplayModelFixtures.CREATED_AT
import com.gijun.commerce.display.domain.DisplayModelFixtures.DURING
import com.gijun.commerce.display.domain.DisplayModelFixtures.ENDS_AT
import com.gijun.commerce.display.domain.DisplayModelFixtures.STARTS_AT
import com.gijun.commerce.display.domain.DisplayModelFixtures.draftPromotion
import com.gijun.commerce.display.domain.DisplayModelFixtures.uuid
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.service.AdminDisplayCursorCodec
import com.gijun.commerce.display.domain.display.vo.AdminDisplayCursor
import com.gijun.commerce.display.domain.display.vo.PageSize
import com.gijun.commerce.display.domain.promotion.enums.PromotionPlacement
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.WebFixtures
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.WebFixtures.expectError
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

@DisplayName("행사 조회 웹 어댑터")
class PromotionQueryWebAdapterTest :
    FunSpec({
        var visible = VisiblePromotionsResult(null, emptyList())
        val getVisiblePromotions =
            object : GetVisiblePromotionsUseCase {
                override suspend fun getVisiblePromotions(): VisiblePromotionsResult = visible
            }
        val received = mutableListOf<ListAdminPromotionsQuery>()
        val listAdminPromotions =
            object : ListAdminPromotionsUseCase {
                override suspend fun listAdminPromotions(query: ListAdminPromotionsQuery): AdminPromotionPageResult {
                    received += query
                    val rows = listOf(draftPromotion(2).publish(DURING, ACTOR), draftPromotion(1))
                    return AdminPromotionPageResult.of(rows, PageSize(1), DURING)
                }
            }
        val public = WebFixtures.client(PromotionQueryWebAdapter(getVisiblePromotions))
        val admin = WebFixtures.client(PromotionAdminQueryWebAdapter(listAdminPromotions))

        beforeTest { received.clear() }

        test("노출 중인 행사가 없으면 띠는 null 이고 배너는 빈 배열이다") {
            visible = VisiblePromotionsResult(null, emptyList())

            public
                .get()
                .uri("/api/display/promotions")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data.strip")
                .doesNotExist()
                .jsonPath("$.data.banners.length()")
                .isEqualTo(0)
        }

        test("띠와 배너를 ID · 제목 · 주소 · 기간과 함께 준다") {
            visible =
                VisiblePromotionsResult(
                    strip = PromotionResult.from(draftPromotion(9, placement = PromotionPlacement.STRIP, imageUrl = null)),
                    banners =
                        listOf(
                            PromotionResult.from(draftPromotion(1, linkUrl = "/exhibitions/${uuid(5)}")),
                            PromotionResult.from(draftPromotion(2)),
                        ),
                )

            public
                .get()
                .uri("/api/display/promotions")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data.strip.promotionId")
                .isEqualTo(uuid(9))
                .jsonPath("$.data.strip.title")
                .isEqualTo("방송 시작 세트")
                .jsonPath("$.data.strip.imageUrl")
                .doesNotExist()
                .jsonPath("$.data.banners.length()")
                .isEqualTo(2)
                .jsonPath("$.data.banners[0].promotionId")
                .isEqualTo(uuid(1))
                .jsonPath("$.data.banners[0].imageUrl")
                .isEqualTo("/images/banners/stream.webp")
                .jsonPath("$.data.banners[0].linkUrl")
                .isEqualTo("/exhibitions/${uuid(5)}")
                .jsonPath("$.data.banners[0].startsAt")
                .isEqualTo(STARTS_AT.toString())
                .jsonPath("$.data.banners[0].endsAt")
                .isEqualTo(ENDS_AT.toString())
                .jsonPath("$.data.banners[0].status")
                .doesNotExist()
                .jsonPath("$.data.banners[1].promotionId")
                .isEqualTo(uuid(2))
        }

        test("관리자 목록은 조건 없이 부르면 기본 크기로 묻고 항목 · 노출 여부 · 다음 커서를 준다") {
            admin
                .get()
                .uri("/api/admin/display/promotions")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data.items.length()")
                .isEqualTo(1)
                .jsonPath("$.data.items[0].promotionId")
                .isEqualTo(uuid(2))
                .jsonPath("$.data.items[0].status")
                .isEqualTo("PUBLISHED")
                .jsonPath("$.data.items[0].visible")
                .isEqualTo(true)
                .jsonPath("$.data.items[0].displayOrder")
                .isEqualTo(3)
                .jsonPath("$.data.nextCursor")
                .isEqualTo(
                    AdminDisplayCursorCodec.encode(AdminDisplayCursor(AdminDisplayCursor.Kind.PROMOTION, CREATED_AT, uuid(2))),
                )

            received.single() shouldBe ListAdminPromotionsQuery()
        }

        test("관리자 목록의 행에 감사 값이 실리지 않는다") {
            val body =
                admin
                    .get()
                    .uri("/api/admin/display/promotions")
                    .exchange()
                    .expectStatus()
                    .isOk
                    .expectBody()
                    .jsonPath("$.data.items[0].publishedAt")
                    .isEqualTo(DURING.toString())

            listOf("createdAt", "createdBy", "updatedAt", "updatedBy").forEach { body.jsonPath("$.data.items[0].$it").doesNotExist() }
        }

        test("관리자 목록의 상태 · 크기 · 커서가 조회 조건으로 넘어간다") {
            val cursor = AdminDisplayCursor(AdminDisplayCursor.Kind.PROMOTION, CREATED_AT, uuid(2))

            admin
                .get()
                .uri("/api/admin/display/promotions?status=ENDED&size=50&cursor={cursor}", AdminDisplayCursorCodec.encode(cursor))
                .exchange()
                .expectStatus()
                .isOk

            received.single() shouldBe ListAdminPromotionsQuery(DisplayStatus.ENDED, PageSize(50), cursor)
        }

        test("틀린 상태 · 크기 · 커서는 400 INVALID_REQUEST 이고 유스케이스를 부르지 않는다") {
            val exhibitionCursor =
                AdminDisplayCursorCodec.encode(AdminDisplayCursor(AdminDisplayCursor.Kind.EXHIBITION, CREATED_AT, uuid(2)))

            listOf("status=HIDDEN", "size=0", "size=51", "size=many", "cursor=opaque", "cursor=$exhibitionCursor").forEach { bad ->
                admin
                    .get()
                    .uri("/api/admin/display/promotions?$bad")
                    .exchange()
                    .expectError(400, "INVALID_REQUEST")
            }

            received.shouldBeEmpty()
        }
    })
