package com.gijun.commerce.display.infrastructure.adapter.outbound.client

import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.display.infrastructure.adapter.outbound.client.CatalogClientFixture.catalog
import com.gijun.commerce.shared.infrastructure.kafka.InfrastructureUnavailableException
import feign.FeignException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.micrometer.tracing.Tracer
import java.time.Duration
import java.time.Instant
import org.springframework.cloud.openfeign.FeignClientProperties
import org.springframework.context.ConfigurableApplicationContext

@DisplayName("catalog 상품 조회 클라이언트")
class CatalogProductClientAdapterTest :
    FunSpec({
        val catalog = FakeCatalog()
        val unusedAddress = "http://127.0.0.1:1"
        lateinit var context: ConfigurableApplicationContext

        beforeSpec { context = CatalogClientFixture.start(catalog.address) }

        afterSpec {
            context.close()
            catalog.close()
        }

        beforeTest { catalog.reset() }

        fun adapter() = context.catalog()

        test("첫 페이지는 커서 없이 묻고 응답의 상품과 다음 커서를 사본으로 읽는다") {
            catalog.body =
                """{"data":{"items":[""" +
                """{"productId":"P0001","categoryId":"C0003","name":"머그컵","price":12000,""" +
                """"imageUrl":"/images/products/mug.webp","publishedAt":"2026-12-05T01:02:03.123456Z"},""" +
                """{"productId":"P0002","categoryId":"C0004","name":"접시","price":8000,"imageUrl":null,""" +
                """"publishedAt":"2026-12-05T02:00:00Z"}],"nextCursor":"b3BhcXVl"},"error":null}"""

            val page = adapter().fetchPublishedProducts(50, null)

            catalog.requests.toList() shouldContainExactly listOf("/internal/products?size=50")
            catalog.versions.toList() shouldContainExactly listOf("1")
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
            catalog.body = """{"data":{"items":[],"nextCursor":null}}"""

            val page = adapter().fetchPublishedProducts(20, "b3BhcXVl")

            catalog.requests.toList() shouldContainExactly listOf("/internal/products?size=20&cursor=b3BhcXVl")
            page.items shouldBe emptyList()
            page.nextCursor shouldBe null
        }

        test("5xx 와 400 은 예외로 올라온다. 5xx 는 닿지 못한 것으로 바꾸고 4xx 는 그대로 던진다") {
            catalog.status = 503
            catalog.body = """{"error":{"code":"UNAVAILABLE","message":"잠시 뒤"}}"""
            shouldThrow<InfrastructureUnavailableException> { adapter().fetchPublishedProducts(50, null) }
                .cause
                .shouldBeInstanceOf<FeignException>()
                .status() shouldBe 503
            catalog.requests.size shouldBe 1

            catalog.status = 400
            catalog.body = """{"error":{"code":"INVALID_REQUEST","message":"cursor"}}"""
            shouldThrow<FeignException.FeignClientException> { adapter().fetchPublishedProducts(50, "bad") }.status() shouldBe 400
        }

        test("읽을 수 없는 응답은 예외로 올라온다") {
            catalog.body = "<html>"
            shouldThrow<InfrastructureUnavailableException> { adapter().fetchPublishedProducts(50, null) }

            catalog.body = """{"data":null}"""
            shouldThrow<InfrastructureUnavailableException> { adapter().fetchPublishedProducts(50, null) }

            catalog.body = """{"data":{"nextCursor":"c1"}}"""
            shouldThrow<InfrastructureUnavailableException> { adapter().fetchPublishedProducts(50, null) }

            catalog.body = """{"data":{"items":[{"productId":"mug","name":"머그컵","price":12000,"publishedAt":"2026-12-05T02:00:00Z"}]}}"""
            shouldThrow<InfrastructureUnavailableException> { adapter().fetchPublishedProducts(50, null) }

            catalog.body = """{"data":{"items":[{"productId":"P0001","name":"머그컵","price":12000,"publishedAt":"어제"}]}}"""
            shouldThrow<InfrastructureUnavailableException> { adapter().fetchPublishedProducts(50, null) }
        }

        test("응답이 timeout 보다 늦으면 예외로 올라온다") {
            CatalogClientFixture
                .start(catalog.address, "spring.cloud.openfeign.client.config.catalog-service.read-timeout=200")
                .use { impatient ->
                    catalog.body = """{"data":{"items":[],"nextCursor":null}}"""
                    catalog.delay = Duration.ofSeconds(2)

                    shouldThrow<InfrastructureUnavailableException> { impatient.catalog().fetchPublishedProducts(50, null) }
                    catalog.requests.size shouldBe 1
                }
        }

        test("닿지 않는 주소는 예외로 올라온다") {
            CatalogClientFixture.start(unusedAddress).use { unreachable ->
                shouldThrow<InfrastructureUnavailableException> { unreachable.catalog().fetchPublishedProducts(50, null) }
            }
        }

        test("연결 · 응답 timeout 은 config-repo 에 3초로 적혀 있다") {
            val timeouts = context.getBean(FeignClientProperties::class.java).config.getValue("catalog-service")

            timeouts.connectTimeout shouldBe 3_000
            timeouts.readTimeout shouldBe 3_000
        }

        test("부르는 쪽의 trace 가 catalog 로 이어진다") {
            catalog.body = """{"data":{"items":[],"nextCursor":null}}"""
            val tracer = context.getBean(Tracer::class.java)
            val span = tracer.nextSpan().name("backfill").start()

            tracer.withSpan(span).use { adapter().fetchPublishedProducts(50, null) }
            span.end()

            catalog.traceParents
                .single()
                .shouldNotBeNull()
                .split("-")[1] shouldBe span.context().traceId()
        }
    })
