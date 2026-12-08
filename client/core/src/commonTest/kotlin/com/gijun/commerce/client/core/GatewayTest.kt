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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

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

class GatewayTest {
    @Test
    fun jsonReaderReadsObjectsArraysAndScalars() {
        val parsed = JsonReader.parse(""" {"a":[1,-2,3.5,true,false,null],"b":{"c":"한\"글\n\u0041\/"},"d":[],"e":{}} """) as Map<*, *>
        assertEquals(listOf(1L, -2L, 3.5, true, false, null), parsed["a"])
        assertEquals(mapOf("c" to "한\"글\nA/"), parsed["b"])
        assertEquals(emptyList<Any?>(), parsed["d"])
        assertEquals(emptyMap<String, Any?>(), parsed["e"])
        assertEquals(100_000_000_000L, JsonReader.parse("100000000000"))
    }

    @Test
    fun jsonReaderRejectsBrokenText() {
        listOf("", "{", "[1,", "{\"a\"}", "\"열림", "tru", "{} x", "<html>").forEach { text ->
            assertFailsWith<JsonFormatException>(text) { JsonReader.parse(text) }
        }
    }

    @Test
    fun categoriesReadsTreeWithVersionHeader() =
        runTest {
            val transport =
                replying(
                    """{"data":[{"categoryId":"C0001","name":"주변기기","depth":1,"parentId":null,"children":[
                    {"categoryId":"C0002","name":"입력 장치","depth":2,"parentId":"C0001","children":[
                    {"categoryId":"C0003","name":"키보드","depth":3,"parentId":"C0002","children":[]}]}]}],"error":null}""",
                )

            val tree = GatewayCommerceApi(transport).categories()

            val call = transport.calls.single()
            assertEquals("/api/categories", call.path)
            assertEquals(emptyList(), call.query)
            assertEquals("1", call.headers["X-API-Version"])
            assertEquals("C0001", tree.single().categoryId)
            assertNull(tree.single().parentId)
            val leaf =
                tree
                    .single()
                    .children
                    .single()
                    .children
                    .single()
            assertEquals("키보드", leaf.name)
            assertEquals(3, leaf.depth)
            assertEquals("C0002", leaf.parentId)
        }

    @Test
    fun productsSendsQueryAndReadsPage() =
        runTest {
            val transport =
                replying(
                    """{"data":{"items":[
                    {"productId":"P0001","categoryId":"C0003","name":"키보드","price":89000,"imageUrl":"/images/products/k.webp","publishedAt":"2026-12-02T00:00:00Z"},
                    {"productId":"P0002","categoryId":"C0003","name":"키캡","price":12000,"imageUrl":null,"publishedAt":"2026-12-02T00:01:00Z"}],
                    "nextCursor":"abc"},"error":null}""",
                )

            val page = GatewayCommerceApi(transport).products(ProductQuery("C0001", "  키 ", ProductSort.PRICE_ASC, 2, "prev"))

            val call = transport.calls.single()
            assertEquals("/api/products", call.path)
            assertEquals(
                listOf("categoryId" to "C0001", "q" to "키", "sort" to "PRICE_ASC", "size" to "2", "cursor" to "prev"),
                call.query,
            )
            assertEquals(listOf("P0001", "P0002"), page.items.map { it.productId })
            assertEquals(89_000L, page.items.first().price)
            assertEquals("/images/products/k.webp", page.items.first().imageUrl)
            assertNull(page.items.last().imageUrl)
            assertEquals("", page.items.first().description)
            assertEquals("abc", page.nextCursor)
        }

    @Test
    fun productsOmitsEmptyFiltersAndReadsLastPage() =
        runTest {
            val transport = replying("""{"data":{"items":[],"nextCursor":null},"error":null}""")

            val page = GatewayCommerceApi(transport).products(ProductQuery(q = "   "))

            assertEquals(listOf("sort" to "LATEST", "size" to "20"), transport.calls.single().query)
            assertEquals(emptyList(), page.items)
            assertNull(page.nextCursor)
        }

    @Test
    fun productReadsDetail() =
        runTest {
            val transport =
                replying(
                    """{"data":{"productId":"P0007","categoryId":"C0003","name":"키보드","description":"적축","price":89000,
                    "imageUrl":null,"publishedAt":"2026-12-02T00:00:00Z"},"error":null}""",
                )

            val product = GatewayCommerceApi(transport).product("P0007")

            assertEquals("/api/products/P0007", transport.calls.single().path)
            assertEquals("적축", product.description)
            assertEquals(89_000L, product.price)
        }

    @Test
    fun serverErrorCodeBecomesApiExceptionWithLocalText() =
        runTest {
            val transport = replying("""{"data":null,"error":{"code":"PRODUCT_NOT_FOUND","message":"product not found"}}""", 404)

            val error = assertFailsWith<ApiException> { GatewayCommerceApi(transport).product("P0404") }

            assertEquals(ApiErrorCode.PRODUCT_NOT_FOUND, error.errorCode)
            assertEquals("상품을 찾을 수 없습니다", ErrorText.of(error))
        }

    @Test
    fun unknownFailureKeepsHttpStatus() =
        runTest {
            val error = assertFailsWith<ApiException> { GatewayCommerceApi(replying("<html>bad gateway</html>", 502)).categories() }

            assertEquals(502, error.httpStatus)
            assertEquals(ErrorText.UNKNOWN, ErrorText.of(error))
        }

    @Test
    fun transportFailureAndBrokenBodyHaveOwnText() =
        runTest {
            val down = FakeTransport { throw IllegalStateException("connection refused") }
            assertEquals(GatewayText.UNREACHABLE, assertFailsWith<ApiException> { GatewayCommerceApi(down).categories() }.message)

            listOf("not json", """{"data":null,"error":null}""", """{"data":{"items":"x"}}""", """{"data":{"items":[{"productId":1}]}}""")
                .forEach { body ->
                    val error = assertFailsWith<ApiException>(body) { GatewayCommerceApi(replying(body)).products() }
                    assertEquals(GatewayText.BROKEN_REPLY, error.message)
                }
        }

    @Test
    fun everythingButCatalogQueriesIsNotConnectedAndSendsNothing() =
        runTest {
            val transport = replying("{}")
            val api = GatewayCommerceApi(transport)

            val errors =
                listOf(
                    assertFailsWith<ApiException> { api.cart() },
                    assertFailsWith<ApiException> { api.setCartLine("P0001", 1) },
                    assertFailsWith<ApiException> { api.orders() },
                    assertFailsWith<ApiException> { api.adminCategories() },
                    assertFailsWith<ApiException> { api.adminProducts() },
                    assertFailsWith<ApiException> { api.uploadProductImage(ImageFile("a.webp", ByteArray(1))) },
                    assertFailsWith<ApiException> { api.stock("P0001") },
                    assertFailsWith<ApiException> { api.adminShipments() },
                )

            errors.forEach { error ->
                assertEquals(GatewayCommerceApi.NOT_CONNECTED, error.code)
                assertEquals(GatewayText.NOT_CONNECTED, ErrorText.of(error))
            }
            assertEquals(emptyList(), transport.calls)
        }

    @Test
    fun backendModeDefaultsToDemoAndRemembersTheQuery() {
        val storage = InMemoryKeyValueStore()
        assertEquals(BackendMode.DEMO, BackendMode.resolve("", storage))
        assertNull(storage.get(StorageKeys.BACKEND))

        assertEquals(BackendMode.GATEWAY, BackendMode.resolve("?sort=LATEST&backend=gateway", storage))
        assertEquals("gateway", storage.get(StorageKeys.BACKEND))
        assertEquals(BackendMode.GATEWAY, BackendMode.resolve("?q=usb", storage))

        assertEquals(BackendMode.GATEWAY, BackendMode.resolve("?backend=nope", storage))
        assertEquals(BackendMode.DEMO, BackendMode.resolve("?backend=demo", storage))
        assertEquals(BackendMode.DEMO, BackendMode.resolve("", storage))
    }

    @Test
    fun backendModeTakesThePageDefaultUntilTheQueryChoosesOne() {
        val storage = InMemoryKeyValueStore()
        assertEquals(BackendMode.MIXED, BackendMode.resolve("", storage, BackendMode.MIXED))
        assertNull(storage.get(StorageKeys.BACKEND))
        assertEquals(BackendMode.DEMO, BackendMode.resolve("?backend=demo", storage, BackendMode.MIXED))
        assertEquals(BackendMode.DEMO, BackendMode.resolve("", storage, BackendMode.MIXED))
        assertEquals(BackendMode.MIXED, BackendMode.resolve("?backend=mixed", storage))
        assertEquals("mixed", storage.get(StorageKeys.BACKEND))
    }

    @Test
    fun mixedReadsCatalogFromGatewayAndLeavesTheRestToTheOther() =
        runTest {
            val transport = replying("""{"data":[]}""")
            val rest = GatewayCommerceApi(replying("{}"))
            val api = MixedCommerceApi(GatewayCommerceApi(transport), rest)

            assertEquals(emptyList(), api.categories())
            assertEquals(1, transport.calls.size)
            assertEquals(GatewayCommerceApi.NOT_CONNECTED, assertFailsWith<ApiException> { api.cart() }.code)
            assertEquals(GatewayCommerceApi.NOT_CONNECTED, assertFailsWith<ApiException> { api.adminProducts() }.code)
            assertEquals(1, transport.calls.size)
        }
}
