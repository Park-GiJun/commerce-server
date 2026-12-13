package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.RecommendationBasis
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.api.DisplayApi
import com.gijun.commerce.client.core.api.UnconnectedDisplayApi
import com.gijun.commerce.client.core.gateway.GatewayCommerceApi
import com.gijun.commerce.client.core.gateway.GatewayDisplayApi
import com.gijun.commerce.client.core.gateway.HttpReply
import com.gijun.commerce.client.core.gateway.HttpTransport
import com.gijun.commerce.client.core.gateway.MixedDisplayApi
import com.gijun.commerce.client.core.model.AdminDisplayQuery
import com.gijun.commerce.client.core.model.DisplayProduct
import com.gijun.commerce.client.core.model.Exhibition
import com.gijun.commerce.client.core.model.Promotions
import com.gijun.commerce.client.core.model.RankedProduct
import com.gijun.commerce.client.core.model.Recommendations
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private class DisplayTransport(
    private val status: Int = 200,
    private val body: String,
) : HttpTransport {
    val paths = mutableListOf<String>()
    val headers = mutableListOf<Map<String, String>>()

    override suspend fun get(
        path: String,
        query: List<Pair<String, String>>,
        headers: Map<String, String>,
    ): HttpReply {
        paths += path
        this.headers += headers
        return HttpReply(status, body)
    }
}

private const val EXHIBITION_ID = "0190a1b2-0000-7000-8000-000000000001"
private const val EXHIBITION =
    """{"exhibitionId":"$EXHIBITION_ID","title":"마우스 주간","description":"한 주 동안 모아 보입니다",""" +
        """"startsAt":"2026-12-10T00:00:00Z","endsAt":"2026-12-17T00:00:00Z","products":[""" +
        """{"productId":"P0002","name":"Takt Akzent 무선","price":129000,"imageUrl":"/images/products/akzent-wireless.webp","categoryId":"C0007"},""" +
        """{"productId":"P0009","name":"Takt Coda 그립 테이프","price":9900,"imageUrl":null,"categoryId":null}]}"""

class GatewayDisplayTest :
    FunSpec({
        test("promotions 는 버전 헤더를 보내고 띠와 배너를 읽는다") {
            val transport =
                DisplayTransport(
                    body =
                        """{"data":{"strip":{"promotionId":"s-1","title":"마우스 주간 띠","imageUrl":null,"linkUrl":"/exhibitions/$EXHIBITION_ID",""" +
                            """"startsAt":"2026-12-10T00:00:00Z","endsAt":"2026-12-17T00:00:00.500Z"},"banners":[""" +
                            """{"promotionId":"b-1","title":"Kadenz 출시 기념전","imageUrl":"/images/banners/kadenz-launch.webp","linkUrl":null,""" +
                            """"startsAt":"2026-12-10T00:00:00Z","endsAt":"2027-01-09T00:00:00Z"}]},"error":null}""",
                )

            val promotions = GatewayDisplayApi(transport).promotions()

            transport.paths shouldBe listOf("/api/display/promotions")
            transport.headers.single()["X-API-Version"] shouldBe "1"
            promotions.strip?.promotionId shouldBe "s-1"
            promotions.strip?.linkUrl shouldBe "/exhibitions/$EXHIBITION_ID"
            promotions.strip?.imageUrl shouldBe null
            promotions.strip?.startsAtMillis shouldBe 1_796_860_800_000L
            promotions.strip?.endsAtMillis shouldBe 1_797_465_600_500L
            promotions.banners.map { it.title } shouldBe listOf("Kadenz 출시 기념전")
            promotions.banners.single().imageUrl shouldBe "/images/banners/kadenz-launch.webp"
        }

        test("띠가 없고 배너가 없으면 빈 이벤트다") {
            val promotions = GatewayDisplayApi(DisplayTransport(body = """{"data":{"strip":null,"banners":[]}}""")).promotions()

            promotions shouldBe Promotions()
        }

        test("exhibitions 는 기획전과 상품을 읽는다") {
            val transport = DisplayTransport(body = """{"data":{"items":[$EXHIBITION]}}""")

            val exhibition = GatewayDisplayApi(transport).exhibitions().single()

            transport.paths shouldBe listOf("/api/display/exhibitions")
            exhibition.exhibitionId shouldBe EXHIBITION_ID
            exhibition.title shouldBe "마우스 주간"
            exhibition.description shouldBe "한 주 동안 모아 보입니다"
            exhibition.endsAtMillis - exhibition.startsAtMillis shouldBe 7 * 24 * 60 * 60 * 1000L
            exhibition.products shouldBe
                listOf(
                    DisplayProduct("P0002", "Takt Akzent 무선", 129_000, "/images/products/akzent-wireless.webp", "C0007"),
                    DisplayProduct("P0009", "Takt Coda 그립 테이프", 9_900),
                )
        }

        test("exhibition 은 기획전 하나를 그 주소로 읽는다") {
            val transport = DisplayTransport(body = """{"data":$EXHIBITION}""")

            val exhibition = GatewayDisplayApi(transport).exhibition(EXHIBITION_ID)

            transport.paths shouldBe listOf("/api/display/exhibitions/$EXHIBITION_ID")
            exhibition.products.size shouldBe 2
        }

        test("없는 기획전은 서버의 에러코드로 올라온다") {
            val transport = DisplayTransport(404, """{"data":null,"error":{"code":"EXHIBITION_NOT_FOUND","message":"없다"}}""")

            val error = shouldThrow<ApiException> { GatewayDisplayApi(transport).exhibition(EXHIBITION_ID) }

            error.code shouldBe ApiErrorCode.EXHIBITION_NOT_FOUND.name
        }

        test("읽을 수 없는 응답은 깨진 응답이다") {
            listOf(
                """{"data":{"strip":null}}""",
                """{"data":{"strip":{"promotionId":"s-1"},"banners":[]}}""",
                """{"data":{"strip":null,"banners":[{"promotionId":"b-1","title":"배너","startsAt":"어제","endsAt":"2026-12-17T00:00:00Z"}]}}""",
                """<html>""",
            ).forEach { body ->
                withClue(body) {
                    shouldThrow<ApiException> { GatewayDisplayApi(DisplayTransport(body = body)).promotions() }.code shouldBe GatewayCommerceApi.BROKEN_REPLY
                }
            }
        }

        test("gateway 전시는 순위 · 맞춤상품 · 관리자 기능이 연결되지 않았다") {
            val api = GatewayDisplayApi(DisplayTransport(body = "{}"))

            shouldThrow<ApiException> { api.popularRanking() }.code shouldBe GatewayCommerceApi.NOT_CONNECTED
            shouldThrow<ApiException> { api.recommendations() }.code shouldBe GatewayCommerceApi.NOT_CONNECTED
            shouldThrow<ApiException> { api.adminPromotions(AdminDisplayQuery()) }.code shouldBe GatewayCommerceApi.NOT_CONNECTED
        }

        test("mixed 전시는 이벤트 · 기획전을 앞의 것에서, 순위 · 맞춤상품을 뒤의 것에서 읽고 관리자 기능은 연결하지 않는다") {
            val ranked = listOf(RankedProduct(1, DisplayProduct("P0001", "더미 상품", 1_000)))
            val recommended = Recommendations(RecommendationBasis.POPULAR, ranked.map { it.product })
            val rankings =
                object : DisplayApi by UnconnectedDisplayApi {
                    override suspend fun popularRanking(size: Int): List<RankedProduct> = ranked

                    override suspend fun realtimeRanking(size: Int): List<RankedProduct> = ranked

                    override suspend fun recommendations(size: Int): Recommendations = recommended

                    override suspend fun promotions(): Promotions = error("더미의 이벤트를 읽으면 안 된다")

                    override suspend fun exhibitions(): List<Exhibition> = error("더미의 기획전을 읽으면 안 된다")
                }
            val transport = DisplayTransport(body = """{"data":{"strip":null,"banners":[],"items":[]}}""")
            val api = MixedDisplayApi(GatewayDisplayApi(transport), rankings)

            api.promotions() shouldBe Promotions()
            api.exhibitions() shouldBe emptyList()
            api.popularRanking() shouldBe ranked
            api.realtimeRanking() shouldBe ranked
            api.recommendations() shouldBe recommended
            transport.paths shouldBe listOf("/api/display/promotions", "/api/display/exhibitions")
            shouldThrow<ApiException> { api.adminExhibitions(AdminDisplayQuery()) }.code shouldBe GatewayCommerceApi.NOT_CONNECTED
            shouldThrow<ApiException> { api.publishPromotion("p-1") }.code shouldBe GatewayCommerceApi.NOT_CONNECTED
        }
    })
