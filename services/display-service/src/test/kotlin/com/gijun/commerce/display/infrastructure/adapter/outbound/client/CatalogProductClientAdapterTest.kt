package com.gijun.commerce.display.infrastructure.adapter.outbound.client

import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.display.shared.infrastructure.config.CatalogClientConfig
import com.gijun.commerce.shared.infrastructure.kafka.InfrastructureUnavailableException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import java.time.Duration
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.WebClientRequestException
import org.springframework.web.reactive.function.client.WebClientResponseException
import reactor.core.publisher.Mono
import reactor.netty.DisposableServer
import reactor.netty.http.server.HttpServer

@DisplayName("catalog 상품 조회 클라이언트")
class CatalogProductClientAdapterTest :
    FunSpec({
        val requests = CopyOnWriteArrayList<String>()
        val versions = CopyOnWriteArrayList<String?>()
        var status = 200
        var body = ""
        var delay: Duration = Duration.ZERO
        lateinit var server: DisposableServer

        beforeSpec {
            server =
                HttpServer
                    .create()
                    .host("127.0.0.1")
                    .port(0)
                    .handle { request, response ->
                        requests += request.uri()
                        versions += request.requestHeaders().get("X-API-Version")
                        response
                            .status(status)
                            .header("Content-Type", "application/json")
                            .sendString(Mono.just(body).delayElement(delay))
                    }.bindNow()
        }

        afterSpec { server.disposeNow() }

        beforeTest {
            requests.clear()
            versions.clear()
            status = 200
            body = ""
            delay = Duration.ZERO
        }

        fun adapter(timeout: Duration = Duration.ofSeconds(3)) =
            CatalogProductClientAdapter(
                CatalogClientConfig.catalogProductHttpClient(WebClient.builder(), "http://127.0.0.1:${server.port()}", timeout),
            )

        test("첫 페이지는 커서 없이 묻고 응답의 상품과 다음 커서를 사본으로 읽는다") {
            body =
                """{"data":{"items":[""" +
                """{"productId":"P0001","categoryId":"C0003","name":"머그컵","price":12000,""" +
                """"imageUrl":"/images/products/mug.webp","publishedAt":"2026-12-05T01:02:03.123456Z"},""" +
                """{"productId":"P0002","categoryId":"C0004","name":"접시","price":8000,"imageUrl":null,""" +
                """"publishedAt":"2026-12-05T02:00:00Z"}],"nextCursor":"b3BhcXVl"},"error":null}"""

            val page = adapter().fetchPublishedProducts(50, null)

            requests.toList() shouldContainExactly listOf("/internal/products?size=50")
            versions.toList() shouldContainExactly listOf("1")
            page.nextCursor shouldBe "b3BhcXVl"
            page.items.map { it.productId } shouldContainExactly listOf(ProductId("P0001"), ProductId("P0002"))
            page.items[0].categoryId shouldBe CategoryId("C0003")
            page.items[0].name shouldBe "머그컵"
            page.items[0].price shouldBe Money(12_000)
            page.items[0].imageUrl shouldBe ImageUrl("/images/products/mug.webp")
            page.items[0].publishedAt shouldBe Instant.parse("2026-12-05T01:02:03.123456Z")
            page.items[1].imageUrl shouldBe null
        }

        test("다음 페이지는 받은 커서를 그대로 돌려보내고, 다음 커서가 없으면 마지막 페이지다") {
            body = """{"data":{"items":[],"nextCursor":null}}"""

            val page = adapter().fetchPublishedProducts(20, "b3BhcXVl")

            requests.toList() shouldContainExactly listOf("/internal/products?size=20&cursor=b3BhcXVl")
            page.items shouldBe emptyList()
            page.nextCursor shouldBe null
        }

        test("5xx 와 400 은 예외로 올라온다") {
            status = 503
            body = """{"error":{"code":"UNAVAILABLE","message":"잠시 뒤"}}"""
            shouldThrow<WebClientResponseException> { adapter().fetchPublishedProducts(50, null) }.statusCode.value() shouldBe 503

            status = 400
            body = """{"error":{"code":"INVALID_REQUEST","message":"cursor"}}"""
            shouldThrow<WebClientResponseException> { adapter().fetchPublishedProducts(50, "bad") }.statusCode.value() shouldBe 400
        }

        test("읽을 수 없는 응답은 예외로 올라온다") {
            body = """{"data":null}"""
            shouldThrow<InfrastructureUnavailableException> { adapter().fetchPublishedProducts(50, null) }

            body = """{"data":{"nextCursor":"c1"}}"""
            shouldThrow<InfrastructureUnavailableException> { adapter().fetchPublishedProducts(50, null) }

            body = """{"data":{"items":[{"productId":"mug","name":"머그컵","price":12000,"publishedAt":"2026-12-05T02:00:00Z"}]}}"""
            shouldThrow<InfrastructureUnavailableException> { adapter().fetchPublishedProducts(50, null) }

            body = """{"data":{"items":[{"productId":"P0001","name":"머그컵","price":12000,"publishedAt":"어제"}]}}"""
            shouldThrow<InfrastructureUnavailableException> { adapter().fetchPublishedProducts(50, null) }
        }

        test("응답이 timeout 보다 늦으면 예외로 올라온다") {
            body = """{"data":{"items":[],"nextCursor":null}}"""
            delay = Duration.ofSeconds(2)

            shouldThrow<WebClientRequestException> { adapter(timeout = Duration.ofMillis(200)).fetchPublishedProducts(50, null) }
        }

        test("닿지 않는 주소는 예외로 올라온다") {
            val unreachable =
                CatalogProductClientAdapter(
                    CatalogClientConfig.catalogProductHttpClient(WebClient.builder(), "http://127.0.0.1:1", Duration.ofMillis(500)),
                )

            shouldThrow<WebClientRequestException> { unreachable.fetchPublishedProducts(50, null) }
        }
    })
