package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.ProductSort
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.gateway.BackendMode
import com.gijun.commerce.client.core.gateway.GatewayCommerceApi
import com.gijun.commerce.client.core.gateway.MixedCommerceApi
import com.gijun.commerce.client.core.gateway.HttpReply
import com.gijun.commerce.client.core.gateway.HttpTransport
import com.gijun.commerce.client.core.gateway.JsonFormatException
import com.gijun.commerce.client.core.gateway.JsonReader
import com.gijun.commerce.client.core.model.ImageFile
import com.gijun.commerce.client.core.model.ProductQuery
import com.gijun.commerce.client.core.platform.InMemoryKeyValueStore
import com.gijun.commerce.client.core.store.StorageKeys
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.core.text.GatewayText
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private class Call(
    val path: String,
    val query: List<Pair<String, String>>,
    val headers: Map<String, String>,
)

private class FakeTransport(
    private val reply: () -> HttpReply,
) : HttpTransport {
    val calls = mutableListOf<Call>()

    override suspend fun get(
        path: String,
        query: List<Pair<String, String>>,
        headers: Map<String, String>,
    ): HttpReply {
        calls += Call(path, query, headers)
        return reply()
    }
}

private fun replying(
    body: String,
    status: Int = 200,
) = FakeTransport { HttpReply(status, body) }

class GatewayTest :
    FunSpec({
        test("JsonReader 는 객체 · 배열 · 스칼라를 읽는다") {
            val parsed = JsonReader.parse(""" {"a":[1,-2,3.5,true,false,null],"b":{"c":"한\"글\n\u0041\/"},"d":[],"e":{}} """) as Map<*, *>
            parsed["a"] shouldBe listOf(1L, -2L, 3.5, true, false, null)
            parsed["b"] shouldBe mapOf("c" to "한\"글\nA/")
            parsed["d"] shouldBe emptyList<Any?>()
            parsed["e"] shouldBe emptyMap<String, Any?>()
            JsonReader.parse("100000000000") shouldBe 100_000_000_000L
        }

        test("JsonReader 는 깨진 글을 받지 않는다") {
            listOf("", "{", "[1,", "{\"a\"}", "\"열림", "tru", "{} x", "<html>").forEach { text ->
                withClue(text) { shouldThrow<JsonFormatException> { JsonReader.parse(text) } }
            }
        }

        test("categories 는 버전 헤더를 보내고 분류 나무를 읽는다") {
            val transport =
                replying(
                    """{"data":[{"categoryId":"C0001","name":"주변기기","depth":1,"parentId":null,"children":[
                    {"categoryId":"C0002","name":"입력 장치","depth":2,"parentId":"C0001","children":[
                    {"categoryId":"C0003","name":"키보드","depth":3,"parentId":"C0002","children":[]}]}]}],"error":null}""",
                )

            val tree = GatewayCommerceApi(transport).categories()

            val call = transport.calls.single()
            call.path shouldBe "/api/categories"
            call.query shouldBe emptyList()
            call.headers["X-API-Version"] shouldBe "1"
            tree.single().categoryId shouldBe "C0001"
            tree.single().parentId shouldBe null
            val leaf =
                tree
                    .single()
                    .children
                    .single()
                    .children
                    .single()
            leaf.name shouldBe "키보드"
            leaf.depth shouldBe 3
            leaf.parentId shouldBe "C0002"
        }

        test("products 는 쿼리를 보내고 페이지를 읽는다") {
            val transport =
                replying(
                    """{"data":{"items":[
                    {"productId":"P0001","categoryId":"C0003","name":"키보드","price":89000,"imageUrl":"/images/products/k.webp","publishedAt":"2026-12-02T00:00:00Z"},
                    {"productId":"P0002","categoryId":"C0003","name":"키캡","price":12000,"imageUrl":null,"publishedAt":"2026-12-02T00:01:00Z"}],
                    "nextCursor":"abc"},"error":null}""",
                )

            val page = GatewayCommerceApi(transport).products(ProductQuery("C0001", "  키 ", ProductSort.PRICE_ASC, 2, "prev"))

            val call = transport.calls.single()
            call.path shouldBe "/api/products"
            call.query shouldBe listOf("categoryId" to "C0001", "q" to "키", "sort" to "PRICE_ASC", "size" to "2", "cursor" to "prev")
            page.items.map { it.productId } shouldBe listOf("P0001", "P0002")
            page.items.first().price shouldBe 89_000L
            page.items.first().imageUrl shouldBe "/images/products/k.webp"
            page.items.last().imageUrl shouldBe null
            page.items.first().description shouldBe ""
            page.nextCursor shouldBe "abc"
        }

        test("products 는 빈 조건을 보내지 않고 마지막 페이지를 읽는다") {
            val transport = replying("""{"data":{"items":[],"nextCursor":null},"error":null}""")

            val page = GatewayCommerceApi(transport).products(ProductQuery(q = "   "))

            transport.calls.single().query shouldBe listOf("sort" to "LATEST", "size" to "20")
            page.items shouldBe emptyList()
            page.nextCursor shouldBe null
        }

        test("product 는 상세를 읽는다") {
            val transport =
                replying(
                    """{"data":{"productId":"P0007","categoryId":"C0003","name":"키보드","description":"적축","price":89000,
                    "imageUrl":null,"publishedAt":"2026-12-02T00:00:00Z"},"error":null}""",
                )

            val product = GatewayCommerceApi(transport).product("P0007")

            transport.calls.single().path shouldBe "/api/products/P0007"
            product.description shouldBe "적축"
            product.price shouldBe 89_000L
        }

        test("서버의 에러코드는 콘솔의 문구를 단 ApiException 이 된다") {
            val transport = replying("""{"data":null,"error":{"code":"PRODUCT_NOT_FOUND","message":"product not found"}}""", 404)

            val error = shouldThrow<ApiException> { GatewayCommerceApi(transport).product("P0404") }

            error.errorCode shouldBe ApiErrorCode.PRODUCT_NOT_FOUND
            ErrorText.of(error) shouldBe "상품을 찾을 수 없습니다"
        }

        test("모르는 실패는 HTTP status 를 남긴다") {
            val error = shouldThrow<ApiException> { GatewayCommerceApi(replying("<html>bad gateway</html>", 502)).categories() }

            error.httpStatus shouldBe 502
            ErrorText.of(error) shouldBe ErrorText.UNKNOWN
        }

        test("전송 실패와 깨진 본문은 문구가 따로 있다") {
            val down = FakeTransport { throw IllegalStateException("connection refused") }
            shouldThrow<ApiException> { GatewayCommerceApi(down).categories() }.message shouldBe GatewayText.UNREACHABLE

            listOf("not json", """{"data":null,"error":null}""", """{"data":{"items":"x"}}""", """{"data":{"items":[{"productId":1}]}}""")
                .forEach { body ->
                    val error = withClue(body) { shouldThrow<ApiException> { GatewayCommerceApi(replying(body)).products() } }
                    error.message shouldBe GatewayText.BROKEN_REPLY
                }
        }

        test("카탈로그 조회 말고는 연결되지 않았다고 답하고 아무것도 보내지 않는다") {
            val transport = replying("{}")
            val api = GatewayCommerceApi(transport)

            val errors =
                listOf(
                    shouldThrow<ApiException> { api.signup("buyer@example.com", "12345678") },
                    shouldThrow<ApiException> { api.login("buyer@example.com", "12345678") },
                    shouldThrow<ApiException> { api.me() },
                    shouldThrow<ApiException> { api.cart() },
                    shouldThrow<ApiException> { api.setCartLine("P0001", 1) },
                    shouldThrow<ApiException> { api.orders() },
                    shouldThrow<ApiException> { api.adminCategories() },
                    shouldThrow<ApiException> { api.adminProducts() },
                    shouldThrow<ApiException> { api.uploadProductImage(ImageFile("a.webp", ByteArray(1))) },
                    shouldThrow<ApiException> { api.stock("P0001") },
                    shouldThrow<ApiException> { api.adminShipments() },
                )

            errors.forEach { error ->
                error.code shouldBe GatewayCommerceApi.NOT_CONNECTED
                ErrorText.of(error) shouldBe GatewayText.NOT_CONNECTED
            }
            transport.calls shouldBe emptyList()
        }

        test("백엔드 모드는 데모가 기본이고 주소의 값을 기억한다") {
            val storage = InMemoryKeyValueStore()
            BackendMode.resolve("", storage) shouldBe BackendMode.DEMO
            storage.get(StorageKeys.BACKEND) shouldBe null

            BackendMode.resolve("?sort=LATEST&backend=gateway", storage) shouldBe BackendMode.GATEWAY
            storage.get(StorageKeys.BACKEND) shouldBe "gateway"
            BackendMode.resolve("?q=usb", storage) shouldBe BackendMode.GATEWAY

            BackendMode.resolve("?backend=nope", storage) shouldBe BackendMode.GATEWAY
            BackendMode.resolve("?backend=demo", storage) shouldBe BackendMode.DEMO
            BackendMode.resolve("", storage) shouldBe BackendMode.DEMO
        }

        test("백엔드 모드는 주소가 고르기 전까지 페이지의 기본값을 쓴다") {
            val storage = InMemoryKeyValueStore()
            BackendMode.resolve("", storage, BackendMode.MIXED) shouldBe BackendMode.MIXED
            storage.get(StorageKeys.BACKEND) shouldBe null
            BackendMode.resolve("?backend=demo", storage, BackendMode.MIXED) shouldBe BackendMode.DEMO
            BackendMode.resolve("", storage, BackendMode.MIXED) shouldBe BackendMode.DEMO
            BackendMode.resolve("?backend=mixed", storage) shouldBe BackendMode.MIXED
            storage.get(StorageKeys.BACKEND) shouldBe "mixed"
        }

        test("혼합 모드는 카탈로그를 gateway 에서 읽고 나머지는 다른 쪽에 맡긴다") {
            val transport = replying("""{"data":[]}""")
            val rest = GatewayCommerceApi(replying("{}"))
            val api = MixedCommerceApi(GatewayCommerceApi(transport), rest)

            api.categories() shouldBe emptyList()
            transport.calls.size shouldBe 1
            shouldThrow<ApiException> { api.cart() }.code shouldBe GatewayCommerceApi.NOT_CONNECTED
            shouldThrow<ApiException> { api.adminProducts() }.code shouldBe GatewayCommerceApi.NOT_CONNECTED
            transport.calls.size shouldBe 1
        }
    })
