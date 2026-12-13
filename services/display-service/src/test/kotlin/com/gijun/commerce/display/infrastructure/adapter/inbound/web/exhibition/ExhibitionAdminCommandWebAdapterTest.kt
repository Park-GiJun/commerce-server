package com.gijun.commerce.display.infrastructure.adapter.inbound.web.exhibition

import com.gijun.commerce.display.application.dto.command.CreateExhibitionCommand
import com.gijun.commerce.display.application.dto.command.EndExhibitionCommand
import com.gijun.commerce.display.application.dto.command.PublishExhibitionCommand
import com.gijun.commerce.display.application.dto.result.AdminExhibitionResult
import com.gijun.commerce.display.application.dto.result.DisplayProductResult
import com.gijun.commerce.display.application.port.inbound.CreateExhibitionUseCase
import com.gijun.commerce.display.application.port.inbound.EndExhibitionUseCase
import com.gijun.commerce.display.application.port.inbound.PublishExhibitionUseCase
import com.gijun.commerce.display.domain.DisplayModelFixtures.ACTOR
import com.gijun.commerce.display.domain.DisplayModelFixtures.DURING
import com.gijun.commerce.display.domain.DisplayModelFixtures.ENDS_AT
import com.gijun.commerce.display.domain.DisplayModelFixtures.STARTS_AT
import com.gijun.commerce.display.domain.DisplayModelFixtures.draftExhibition
import com.gijun.commerce.display.domain.DisplayModelFixtures.productCopy
import com.gijun.commerce.display.domain.DisplayModelFixtures.uuid
import com.gijun.commerce.display.domain.display.exception.DisplayPeriodEndedException
import com.gijun.commerce.display.domain.exhibition.exception.ExhibitionNotFoundException
import com.gijun.commerce.display.domain.exhibition.exception.InvalidExhibitionStateException
import com.gijun.commerce.display.domain.exhibition.exception.ProductNotDisplayableException
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.WebFixtures
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.WebFixtures.expectError
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.WebFixtures.postJson
import com.gijun.commerce.kernel.exception.DomainException
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

@DisplayName("기획전 관리자 명령 웹 어댑터")
class ExhibitionAdminCommandWebAdapterTest :
    FunSpec({
        val created = mutableListOf<CreateExhibitionCommand>()
        val published = mutableListOf<PublishExhibitionCommand>()
        val ended = mutableListOf<EndExhibitionCommand>()
        var failure: DomainException? = null
        val createExhibition =
            object : CreateExhibitionUseCase {
                override suspend fun createExhibition(command: CreateExhibitionCommand): AdminExhibitionResult {
                    created += command
                    failure?.let { throw it }
                    val exhibition = draftExhibition()
                    val copies = listOf(productCopy("P0001", 11_000), productCopy("P0002", 22_000)).associateBy { it.productId }
                    return AdminExhibitionResult.of(exhibition, DURING, DisplayProductResult.listOf(exhibition, copies))
                }
            }
        val publishExhibition =
            object : PublishExhibitionUseCase {
                override suspend fun publishExhibition(command: PublishExhibitionCommand): AdminExhibitionResult {
                    published += command
                    failure?.let { throw it }
                    return AdminExhibitionResult.of(draftExhibition().publish(DURING, ACTOR), DURING)
                }
            }
        val endExhibition =
            object : EndExhibitionUseCase {
                override suspend fun endExhibition(command: EndExhibitionCommand): AdminExhibitionResult {
                    ended += command
                    failure?.let { throw it }
                    return AdminExhibitionResult.of(draftExhibition().end(DURING, ACTOR), DURING)
                }
            }
        val client = WebFixtures.client(ExhibitionAdminCommandWebAdapter(createExhibition, publishExhibition, endExhibition))
        val base = "/api/admin/display/exhibitions"

        fun body(
            title: String? = "방송 시작 세트",
            description: String? = "마이크부터 조명까지",
            startsAt: String? = STARTS_AT.toString(),
            endsAt: String? = ENDS_AT.toString(),
            displayOrder: Int? = null,
            productIds: List<String>? = listOf("P0002", "P0001"),
        ): String =
            listOfNotNull(
                title?.let { "\"title\":\"$it\"" },
                description?.let { "\"description\":\"$it\"" },
                startsAt?.let { "\"startsAt\":\"$it\"" },
                endsAt?.let { "\"endsAt\":\"$it\"" },
                displayOrder?.let { "\"displayOrder\":$it" },
                productIds?.let { ids -> "\"productIds\":" + ids.joinToString(",", "[", "]") { "\"$it\"" } },
            ).joinToString(",", "{", "}")

        beforeTest {
            created.clear()
            published.clear()
            ended.clear()
            failure = null
        }

        test("만들면 201 이고 본문의 값이 VO 로, 상품의 순서가 그대로, 헤더의 회원이 행위자로 넘어간다") {
            client
                .postJson(base, body(title = " 방송 시작 세트 ", displayOrder = 4), ACTOR.value)
                .expectStatus()
                .isCreated
                .expectBody()
                .jsonPath("$.data.exhibitionId")
                .isEqualTo(uuid(1))
                .jsonPath("$.data.status")
                .isEqualTo("DRAFT")
                .jsonPath("$.data.productCount")
                .isEqualTo(2)
                .jsonPath("$.data.products[0].productId")
                .isEqualTo("P0002")
                .jsonPath("$.data.products[0].price")
                .isEqualTo(22_000)
                .jsonPath("$.data.products[1].productId")
                .isEqualTo("P0001")

            val command = created.single()
            command.title.value shouldBe "방송 시작 세트"
            command.description.value shouldBe "마이크부터 조명까지"
            command.period.startsAt shouldBe STARTS_AT
            command.period.endsAt shouldBe ENDS_AT
            command.displayOrder.value shouldBe 4
            command.products.productIds.map { it.value } shouldBe listOf("P0002", "P0001")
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
                        .jsonPath("$.data.exhibitionId")
                        .isEqualTo(uuid(1))

                listOf("createdAt", "createdBy", "updatedAt", "updatedBy").forEach { response.jsonPath("$.data.$it").doesNotExist() }
            }
        }

        test("설명과 노출 순서가 없으면 빈 설명 · 0 이다") {
            client.postJson(base, body(description = null), ACTOR.value).expectStatus().isCreated

            created.single().description.value shouldBe ""
            created.single().displayOrder.value shouldBe 0
        }

        test("VO 로 만들 수 없는 값은 400 INVALID_REQUEST 이고 유스케이스를 부르지 않는다") {
            listOf(
                body(title = null),
                body(title = "  "),
                body(title = "가".repeat(61)),
                body(description = "가".repeat(501)),
                body(startsAt = null),
                body(startsAt = ENDS_AT.toString(), endsAt = STARTS_AT.toString()),
                body(displayOrder = 1_000),
                body(productIds = null),
                body(productIds = emptyList()),
                body(productIds = (1..21).map { "P%04d".format(it) }),
                body(productIds = listOf("P0001", "P0001")),
                body(productIds = listOf("mug")),
            ).forEach { bad ->
                client.postJson(base, bad, ACTOR.value).expectError(400, "INVALID_REQUEST")
            }
            client.postJson(base, body(), "admin").expectError(400, "INVALID_REQUEST")

            created.shouldBeEmpty()
        }

        test("사본이 없는 상품이면 422 PRODUCT_NOT_DISPLAYABLE 이다") {
            failure = ProductNotDisplayableException(listOf("P0009"))

            client.postJson(base, body(), ACTOR.value).expectError(422, "PRODUCT_NOT_DISPLAYABLE")
        }

        test("공개하면 200 PUBLISHED, 종료하면 200 ENDED 이고 경로의 ID 와 행위자가 넘어간다") {
            client
                .postJson("$base/${uuid(1)}/publish", null, ACTOR.value)
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data.status")
                .isEqualTo("PUBLISHED")
                .jsonPath("$.data.visible")
                .isEqualTo(true)
            client
                .postJson("$base/${uuid(2)}/end", null, ACTOR.value)
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data.status")
                .isEqualTo("ENDED")

            published.single().exhibitionId.value shouldBe uuid(1)
            published.single().actorId shouldBe ACTOR
            ended.single().exhibitionId.value shouldBe uuid(2)
            ended.single().actorId shouldBe ACTOR
        }

        test("공개의 거절은 초안이 아니면 409, 끝 시각이 지났으면 422, 없으면 404, ID 꼴이 아니면 400 이다") {
            failure = InvalidExhibitionStateException(uuid(1), "ENDED")
            client.postJson("$base/${uuid(1)}/publish", null, ACTOR.value).expectError(409, "INVALID_EXHIBITION_STATE")
            failure = DisplayPeriodEndedException(uuid(1))
            client.postJson("$base/${uuid(1)}/publish", null, ACTOR.value).expectError(422, "DISPLAY_PERIOD_ENDED")
            failure = ExhibitionNotFoundException(uuid(1))
            client.postJson("$base/${uuid(1)}/end", null, ACTOR.value).expectError(404, "EXHIBITION_NOT_FOUND")
            failure = null
            client.postJson("$base/exhibition-1/publish", null, ACTOR.value).expectError(400, "INVALID_REQUEST")
        }
    })
