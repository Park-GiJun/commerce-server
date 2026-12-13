package com.gijun.commerce.display.infrastructure.adapter.inbound.web.promotion

import com.gijun.commerce.display.application.dto.command.CreatePromotionCommand
import com.gijun.commerce.display.application.dto.command.EndPromotionCommand
import com.gijun.commerce.display.application.dto.command.PublishPromotionCommand
import com.gijun.commerce.display.application.dto.result.AdminPromotionResult
import com.gijun.commerce.display.application.port.inbound.CreatePromotionUseCase
import com.gijun.commerce.display.application.port.inbound.EndPromotionUseCase
import com.gijun.commerce.display.application.port.inbound.PublishPromotionUseCase
import com.gijun.commerce.display.domain.DisplayModelFixtures.ACTOR
import com.gijun.commerce.display.domain.DisplayModelFixtures.DURING
import com.gijun.commerce.display.domain.DisplayModelFixtures.ENDS_AT
import com.gijun.commerce.display.domain.DisplayModelFixtures.STARTS_AT
import com.gijun.commerce.display.domain.DisplayModelFixtures.draftPromotion
import com.gijun.commerce.display.domain.DisplayModelFixtures.uuid
import com.gijun.commerce.display.domain.display.exception.DisplayPeriodEndedException
import com.gijun.commerce.display.domain.promotion.enums.PromotionPlacement
import com.gijun.commerce.display.domain.promotion.exception.InvalidPromotionStateException
import com.gijun.commerce.display.domain.promotion.exception.PromotionNotFoundException
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.WebFixtures
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.WebFixtures.expectError
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.WebFixtures.postJson
import com.gijun.commerce.kernel.exception.DomainException
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

@DisplayName("행사 관리자 명령 웹 어댑터")
class PromotionAdminCommandWebAdapterTest :
    FunSpec({
        val created = mutableListOf<CreatePromotionCommand>()
        val published = mutableListOf<PublishPromotionCommand>()
        val ended = mutableListOf<EndPromotionCommand>()
        var failure: DomainException? = null
        val createPromotion =
            object : CreatePromotionUseCase {
                override suspend fun createPromotion(command: CreatePromotionCommand): AdminPromotionResult {
                    created += command
                    failure?.let { throw it }
                    return AdminPromotionResult.of(draftPromotion(), DURING)
                }
            }
        val publishPromotion =
            object : PublishPromotionUseCase {
                override suspend fun publishPromotion(command: PublishPromotionCommand): AdminPromotionResult {
                    published += command
                    failure?.let { throw it }
                    return AdminPromotionResult.of(draftPromotion().publish(DURING, ACTOR), DURING)
                }
            }
        val endPromotion =
            object : EndPromotionUseCase {
                override suspend fun endPromotion(command: EndPromotionCommand): AdminPromotionResult {
                    ended += command
                    failure?.let { throw it }
                    return AdminPromotionResult.of(draftPromotion().end(DURING, ACTOR), DURING)
                }
            }
        val client = WebFixtures.client(PromotionAdminCommandWebAdapter(createPromotion, publishPromotion, endPromotion))
        val base = "/api/admin/display/promotions"

        fun body(
            placement: String? = "BANNER",
            title: String? = "방송 시작 세트",
            imageUrl: String? = "/images/banners/stream.webp",
            linkUrl: String? = null,
            startsAt: String? = STARTS_AT.toString(),
            endsAt: String? = ENDS_AT.toString(),
            displayOrder: Int? = null,
        ): String =
            listOfNotNull(
                placement?.let { "\"placement\":\"$it\"" },
                title?.let { "\"title\":\"$it\"" },
                imageUrl?.let { "\"imageUrl\":\"$it\"" },
                linkUrl?.let { "\"linkUrl\":\"$it\"" },
                startsAt?.let { "\"startsAt\":\"$it\"" },
                endsAt?.let { "\"endsAt\":\"$it\"" },
                displayOrder?.let { "\"displayOrder\":$it" },
            ).joinToString(",", "{", "}")

        beforeTest {
            created.clear()
            published.clear()
            ended.clear()
            failure = null
        }

        test("배너를 만들면 201 이고 본문의 값이 VO 로, 헤더의 회원이 행위자로 넘어간다") {
            client
                .postJson(base, body(title = "  방송 시작 세트 ", linkUrl = "/exhibitions/${uuid(9)}", displayOrder = 7), ACTOR.value)
                .expectStatus()
                .isCreated
                .expectBody()
                .jsonPath("$.data.promotionId")
                .isEqualTo(uuid(1))
                .jsonPath("$.data.status")
                .isEqualTo("DRAFT")
                .jsonPath("$.data.placement")
                .isEqualTo("BANNER")
                .jsonPath("$.data.visible")
                .isEqualTo(false)
                .jsonPath("$.data.startsAt")
                .isEqualTo(STARTS_AT.toString())
                .jsonPath("$.data.endsAt")
                .isEqualTo(ENDS_AT.toString())

            val command = created.single()
            command.placement shouldBe PromotionPlacement.BANNER
            command.title.value shouldBe "방송 시작 세트"
            command.imageUrl?.value shouldBe "/images/banners/stream.webp"
            command.linkUrl?.value shouldBe "/exhibitions/${uuid(9)}"
            command.period.startsAt shouldBe STARTS_AT
            command.period.endsAt shouldBe ENDS_AT
            command.displayOrder.value shouldBe 7
            command.actorId shouldBe ACTOR
        }

        test("생성 · 공개 · 종료의 응답에 감사 값이 실리지 않는다") {
            listOf(base to body(), "$base/${uuid(1)}/publish" to null, "$base/${uuid(1)}/end" to null).forEach { (uri, json) ->
                val response =
                    client
                        .postJson(uri, json, ACTOR.value)
                        .expectStatus()
                        .is2xxSuccessful
                        .expectBody()
                        .jsonPath("$.data.promotionId")
                        .isEqualTo(uuid(1))

                listOf("createdAt", "createdBy", "updatedAt", "updatedBy").forEach { response.jsonPath("$.data.$it").doesNotExist() }
            }
        }

        test("띠는 이미지 없이 만들고 노출 순서가 없으면 0 이다") {
            client.postJson(base, body(placement = "STRIP", imageUrl = null), ACTOR.value).expectStatus().isCreated

            val command = created.single()
            command.placement shouldBe PromotionPlacement.STRIP
            command.imageUrl shouldBe null
            command.linkUrl shouldBe null
            command.displayOrder.value shouldBe 0
        }

        test("VO 로 만들 수 없는 값은 400 INVALID_REQUEST 이고 유스케이스를 부르지 않는다") {
            listOf(
                body(placement = null),
                body(placement = "POPUP"),
                body(title = null),
                body(title = "   "),
                body(title = "가".repeat(61)),
                body(imageUrl = null),
                body(imageUrl = "images/a.webp"),
                body(linkUrl = "javascript:alert(1)"),
                body(startsAt = null),
                body(endsAt = null),
                body(startsAt = ENDS_AT.toString(), endsAt = ENDS_AT.toString()),
                body(startsAt = ENDS_AT.toString(), endsAt = STARTS_AT.toString()),
                body(displayOrder = -1),
                body(displayOrder = 1_000),
            ).forEach { bad ->
                client.postJson(base, bad, ACTOR.value).expectError(400, "INVALID_REQUEST")
            }
            client.postJson(base, body(), "admin").expectError(400, "INVALID_REQUEST")

            created.shouldBeEmpty()
        }

        test("공개하면 200 PUBLISHED 이고 경로의 ID 와 행위자가 넘어간다") {
            client
                .postJson("$base/${uuid(1)}/publish", null, ACTOR.value)
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data.status")
                .isEqualTo("PUBLISHED")
                .jsonPath("$.data.visible")
                .isEqualTo(true)
                .jsonPath("$.data.publishedAt")
                .isEqualTo(DURING.toString())

            published.single().promotionId.value shouldBe uuid(1)
            published.single().actorId shouldBe ACTOR
        }

        test("공개의 거절은 초안이 아니면 409, 끝 시각이 지났으면 422, 없으면 404 다") {
            failure = InvalidPromotionStateException(uuid(1), "PUBLISHED")
            client.postJson("$base/${uuid(1)}/publish", null, ACTOR.value).expectError(409, "INVALID_PROMOTION_STATE")
            failure = DisplayPeriodEndedException(uuid(1))
            client.postJson("$base/${uuid(1)}/publish", null, ACTOR.value).expectError(422, "DISPLAY_PERIOD_ENDED")
            failure = PromotionNotFoundException(uuid(1))
            client.postJson("$base/${uuid(1)}/publish", null, ACTOR.value).expectError(404, "PROMOTION_NOT_FOUND")
        }

        test("종료하면 200 ENDED 이고 경로의 ID 와 행위자가 넘어간다") {
            client
                .postJson("$base/${uuid(1)}/end", null, ACTOR.value)
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data.status")
                .isEqualTo("ENDED")
                .jsonPath("$.data.endedAt")
                .isEqualTo(DURING.toString())

            ended.single().promotionId.value shouldBe uuid(1)
            ended.single().actorId shouldBe ACTOR
        }

        test("ID 꼴이 아닌 경로는 400 INVALID_REQUEST 다") {
            client.postJson("$base/promotion-1/publish", null, ACTOR.value).expectError(400, "INVALID_REQUEST")
            client.postJson("$base/promotion-1/end", null, ACTOR.value).expectError(400, "INVALID_REQUEST")

            published.shouldBeEmpty()
            ended.shouldBeEmpty()
        }
    })
