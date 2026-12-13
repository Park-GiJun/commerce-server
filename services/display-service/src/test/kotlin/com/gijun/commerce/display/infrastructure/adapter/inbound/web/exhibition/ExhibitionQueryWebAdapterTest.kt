package com.gijun.commerce.display.infrastructure.adapter.inbound.web.exhibition

import com.gijun.commerce.display.application.dto.query.GetAdminExhibitionQuery
import com.gijun.commerce.display.application.dto.query.GetExhibitionQuery
import com.gijun.commerce.display.application.dto.query.ListAdminExhibitionsQuery
import com.gijun.commerce.display.application.dto.result.AdminExhibitionPageResult
import com.gijun.commerce.display.application.dto.result.AdminExhibitionResult
import com.gijun.commerce.display.application.dto.result.DisplayProductResult
import com.gijun.commerce.display.application.dto.result.ExhibitionResult
import com.gijun.commerce.display.application.port.inbound.GetAdminExhibitionUseCase
import com.gijun.commerce.display.application.port.inbound.GetExhibitionUseCase
import com.gijun.commerce.display.application.port.inbound.GetVisibleExhibitionsUseCase
import com.gijun.commerce.display.application.port.inbound.ListAdminExhibitionsUseCase
import com.gijun.commerce.display.domain.DisplayModelFixtures.CREATED_AT
import com.gijun.commerce.display.domain.DisplayModelFixtures.DURING
import com.gijun.commerce.display.domain.DisplayModelFixtures.ENDS_AT
import com.gijun.commerce.display.domain.DisplayModelFixtures.STARTS_AT
import com.gijun.commerce.display.domain.DisplayModelFixtures.draftExhibition
import com.gijun.commerce.display.domain.DisplayModelFixtures.productCopy
import com.gijun.commerce.display.domain.DisplayModelFixtures.uuid
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.service.AdminDisplayCursorCodec
import com.gijun.commerce.display.domain.display.vo.AdminDisplayCursor
import com.gijun.commerce.display.domain.display.vo.PageSize
import com.gijun.commerce.display.domain.exhibition.exception.ExhibitionNotFoundException
import com.gijun.commerce.display.domain.exhibition.model.ExhibitionModel
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.WebFixtures
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.WebFixtures.expectError
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

@DisplayName("기획전 조회 웹 어댑터")
class ExhibitionQueryWebAdapterTest :
    FunSpec({
        val copies = listOf(productCopy("P0001", 11_000), productCopy("P0002", 22_000)).associateBy { it.productId }

        fun result(exhibition: ExhibitionModel) = ExhibitionResult.of(exhibition, DisplayProductResult.listOf(exhibition, copies))

        var visible = emptyList<ExhibitionResult>()
        var found = true
        val asked = mutableListOf<GetExhibitionQuery>()
        val getVisibleExhibitions =
            object : GetVisibleExhibitionsUseCase {
                override suspend fun getVisibleExhibitions(): List<ExhibitionResult> = visible
            }
        val getExhibition =
            object : GetExhibitionUseCase {
                override suspend fun getExhibition(query: GetExhibitionQuery): ExhibitionResult {
                    asked += query
                    if (!found) throw ExhibitionNotFoundException(query.exhibitionId.value)
                    return result(draftExhibition())
                }
            }
        val listed = mutableListOf<ListAdminExhibitionsQuery>()
        val listAdminExhibitions =
            object : ListAdminExhibitionsUseCase {
                override suspend fun listAdminExhibitions(query: ListAdminExhibitionsQuery): AdminExhibitionPageResult {
                    listed += query
                    return AdminExhibitionPageResult.of(listOf(draftExhibition(2), draftExhibition(1)), PageSize(1), DURING)
                }
            }
        val adminAsked = mutableListOf<GetAdminExhibitionQuery>()
        val getAdminExhibition =
            object : GetAdminExhibitionUseCase {
                override suspend fun getAdminExhibition(query: GetAdminExhibitionQuery): AdminExhibitionResult {
                    adminAsked += query
                    if (!found) throw ExhibitionNotFoundException(query.exhibitionId.value)
                    val exhibition = draftExhibition()
                    return AdminExhibitionResult.of(exhibition, DURING, DisplayProductResult.listOf(exhibition, copies))
                }
            }
        val public = WebFixtures.client(ExhibitionQueryWebAdapter(getVisibleExhibitions, getExhibition))
        val admin = WebFixtures.client(ExhibitionAdminQueryWebAdapter(listAdminExhibitions, getAdminExhibition))

        beforeTest {
            visible = emptyList()
            found = true
            asked.clear()
            listed.clear()
            adminAsked.clear()
        }

        test("노출 중인 기획전이 없으면 items 는 빈 배열이다") {
            public
                .get()
                .uri("/api/display/exhibitions")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data.items.length()")
                .isEqualTo(0)
        }

        test("목록은 기획전을 ID · 제목 · 설명 · 기간 · 상품과 함께 준다") {
            visible = listOf(result(draftExhibition(1)), result(draftExhibition(2, productIds = listOf("P0001"))))

            public
                .get()
                .uri("/api/display/exhibitions")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data.items.length()")
                .isEqualTo(2)
                .jsonPath("$.data.items[0].exhibitionId")
                .isEqualTo(uuid(1))
                .jsonPath("$.data.items[0].title")
                .isEqualTo("방송 시작 세트")
                .jsonPath("$.data.items[0].description")
                .isEqualTo("마이크부터 조명까지")
                .jsonPath("$.data.items[0].startsAt")
                .isEqualTo(STARTS_AT.toString())
                .jsonPath("$.data.items[0].endsAt")
                .isEqualTo(ENDS_AT.toString())
                .jsonPath("$.data.items[0].products.length()")
                .isEqualTo(2)
                .jsonPath("$.data.items[0].products[0].productId")
                .isEqualTo("P0002")
                .jsonPath("$.data.items[0].products[0].name")
                .isEqualTo("상품 P0002")
                .jsonPath("$.data.items[0].products[0].price")
                .isEqualTo(22_000)
                .jsonPath("$.data.items[0].products[0].imageUrl")
                .isEqualTo("/images/products/P0002.webp")
                .jsonPath("$.data.items[0].products[0].categoryId")
                .isEqualTo("C0003")
                .jsonPath("$.data.items[0].status")
                .doesNotExist()
                .jsonPath("$.data.items[1].products.length()")
                .isEqualTo(1)
        }

        test("상세는 경로의 ID 로 묻고 기획전과 상품을 준다") {
            public
                .get()
                .uri("/api/display/exhibitions/{id}", uuid(1))
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data.exhibitionId")
                .isEqualTo(uuid(1))
                .jsonPath("$.data.products[1].productId")
                .isEqualTo("P0001")

            asked.single().exhibitionId.value shouldBe uuid(1)
        }

        test("노출 중이 아닌 기획전의 상세는 404, ID 꼴이 아니면 400 이다") {
            found = false

            public
                .get()
                .uri("/api/display/exhibitions/{id}", uuid(1))
                .exchange()
                .expectError(404, "EXHIBITION_NOT_FOUND")
            public
                .get()
                .uri("/api/display/exhibitions/summer")
                .exchange()
                .expectError(400, "INVALID_REQUEST")
            asked.size shouldBe 1
        }

        test("관리자 목록은 기본 크기로 묻고 항목 · 상품 수 · 다음 커서를 준다") {
            admin
                .get()
                .uri("/api/admin/display/exhibitions")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data.items.length()")
                .isEqualTo(1)
                .jsonPath("$.data.items[0].exhibitionId")
                .isEqualTo(uuid(2))
                .jsonPath("$.data.items[0].status")
                .isEqualTo("DRAFT")
                .jsonPath("$.data.items[0].visible")
                .isEqualTo(false)
                .jsonPath("$.data.items[0].productCount")
                .isEqualTo(2)
                .jsonPath("$.data.nextCursor")
                .isEqualTo(
                    AdminDisplayCursorCodec.encode(AdminDisplayCursor(AdminDisplayCursor.Kind.EXHIBITION, CREATED_AT, uuid(2))),
                )

            listed.single() shouldBe ListAdminExhibitionsQuery()
        }

        test("관리자 목록의 상태 · 크기 · 커서가 조회 조건으로 넘어가고, 틀린 값은 400 이다") {
            val cursor = AdminDisplayCursor(AdminDisplayCursor.Kind.EXHIBITION, CREATED_AT, uuid(2))

            admin
                .get()
                .uri("/api/admin/display/exhibitions?status=DRAFT&size=1&cursor={cursor}", AdminDisplayCursorCodec.encode(cursor))
                .exchange()
                .expectStatus()
                .isOk
            listed.single() shouldBe ListAdminExhibitionsQuery(DisplayStatus.DRAFT, PageSize(1), cursor)

            listed.clear()
            listOf("status=draft", "size=0", "size=51", "cursor=opaque").forEach { bad ->
                admin
                    .get()
                    .uri("/api/admin/display/exhibitions?$bad")
                    .exchange()
                    .expectError(400, "INVALID_REQUEST")
            }
            listed.shouldBeEmpty()
        }

        test("관리자 상세는 상태와 함께 기획전과 상품 전부를 주고, 없으면 404 다") {
            admin
                .get()
                .uri("/api/admin/display/exhibitions/{id}", uuid(1))
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data.status")
                .isEqualTo("DRAFT")
                .jsonPath("$.data.products.length()")
                .isEqualTo(2)
            adminAsked.single().exhibitionId.value shouldBe uuid(1)

            found = false
            admin
                .get()
                .uri("/api/admin/display/exhibitions/{id}", uuid(1))
                .exchange()
                .expectError(404, "EXHIBITION_NOT_FOUND")
            admin
                .get()
                .uri("/api/admin/display/exhibitions/summer")
                .exchange()
                .expectError(400, "INVALID_REQUEST")
        }

        test("관리자 목록의 행과 상세에 감사 값이 실리지 않는다") {
            val list =
                admin
                    .get()
                    .uri("/api/admin/display/exhibitions")
                    .exchange()
                    .expectStatus()
                    .isOk
                    .expectBody()
                    .jsonPath("$.data.items[0].exhibitionId")
                    .isEqualTo(uuid(2))
            val detail =
                admin
                    .get()
                    .uri("/api/admin/display/exhibitions/{id}", uuid(1))
                    .exchange()
                    .expectStatus()
                    .isOk
                    .expectBody()
                    .jsonPath("$.data.exhibitionId")
                    .isEqualTo(uuid(1))

            listOf("createdAt", "createdBy", "updatedAt", "updatedBy").forEach {
                list.jsonPath("$.data.items[0].$it").doesNotExist()
                detail.jsonPath("$.data.$it").doesNotExist()
            }
        }
    })
