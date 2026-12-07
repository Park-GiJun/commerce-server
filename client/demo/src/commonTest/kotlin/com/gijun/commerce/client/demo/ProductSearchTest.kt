package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.ProductSort
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.model.ProductQuery
import com.gijun.commerce.client.demo.DemoFixture.Companion.ADDRESS
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE_PEAR
import com.gijun.commerce.client.demo.DemoFixture.Companion.FOOD
import com.gijun.commerce.client.demo.DemoFixture.Companion.MINUTE
import com.gijun.commerce.client.demo.DemoFixture.Companion.PUBLISHED_COUNT
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class ProductSearchTest {
    private suspend fun DemoCommerceApi.walk(query: ProductQuery): List<List<Product>> {
        val pages = mutableListOf<List<Product>>()
        var cursor: String? = null
        do {
            val page = products(query.copy(cursor = cursor))
            pages += page.items
            cursor = page.nextCursor
        } while (cursor != null)
        return pages
    }

    @Test
    fun defaultPageIsTwentyLatestFirstAndCursorReachesTheRestOnce() =
        runTest {
            val api = DemoFixture(user = DemoFixture.ADMIN).api
            val pages = api.walk(ProductQuery())
            assertEquals(listOf(20, PUBLISHED_COUNT - 20), pages.map { it.size })
            val ids = pages.flatten().map { it.productId }
            assertEquals(PUBLISHED_COUNT, ids.toSet().size)
            assertEquals(ids.sortedDescending(), ids)
        }

    @Test
    fun newerPublicationComesFirstAndTiesBreakByProductIdDescending() =
        runTest {
            val demo = DemoFixture(user = DemoFixture.ADMIN)
            demo.advance(MINUTE)
            val late = demo.api.publishProduct(demo.api.createProduct(APPLE_PEAR, "늦게 공개한 사과", "", 5_000).productId)
            val first = demo.api.products(ProductQuery(size = 3)).items.map { it.productId }
            assertEquals(listOf(late.productId, "P0032", "P0031"), first)
        }

    @Test
    fun priceSortsBreakTiesByProductIdAscendingAcrossPages() =
        runTest {
            val demo = DemoFixture(user = DemoFixture.ADMIN)
            val twin = demo.api.publishProduct(demo.api.createProduct(APPLE_PEAR, "같은 값 사과", "", 18_900).productId)
            val ascending = demo.api.walk(ProductQuery(sort = ProductSort.PRICE_ASC, size = 7)).flatten()
            assertEquals(PUBLISHED_COUNT + 1, ascending.map { it.productId }.toSet().size)
            assertEquals(ascending.sortedWith(compareBy<Product> { it.price }.thenBy { it.productId }), ascending)
            assertTrue(ascending.indexOfFirst { it.productId == APPLE } + 1 == ascending.indexOfFirst { it.productId == twin.productId })

            val descending = demo.api.walk(ProductQuery(sort = ProductSort.PRICE_DESC, size = 7)).flatten()
            assertEquals(descending.sortedWith(compareByDescending<Product> { it.price }.thenBy { it.productId }), descending)
            assertEquals(198_000, descending.first().price)
            assertEquals(9_800, descending.last().price)
        }

    @Test
    fun searchMatchesPartOfTheNameIgnoringCaseAndCombinesWithCategory() =
        runTest {
            val api = DemoFixture(user = DemoFixture.ADMIN).api
            assertEquals(listOf("P0012", "P0013"), api.products(ProductQuery(q = "키보드")).items.map { it.productId }.sorted())
            assertEquals(listOf("P0001", "P0018"), api.products(ProductQuery(q = " 사과 ")).items.map { it.productId }.sorted())
            assertEquals(api.products(ProductQuery(q = "KG")).items, api.products(ProductQuery(q = "kg")).items)
            assertEquals(7, api.products(ProductQuery(q = "kg", categoryId = FOOD)).items.size)
            assertEquals(emptyList(), api.products(ProductQuery(q = "키보드", categoryId = FOOD)).items)
            assertEquals(emptyList(), api.products(ProductQuery(q = "가정용")).items)
            assertEquals(20, api.products(ProductQuery(q = "   ")).items.size)
            assertEquals(emptyList(), api.products(ProductQuery(q = "버티컬")).items)
        }

    @Test
    fun lastPageHasNoCursorAndExactFitDoesNotOfferAnEmptyPage() =
        runTest {
            val api = DemoFixture(user = DemoFixture.ADMIN).api
            assertNull(api.products(ProductQuery(q = "키보드", size = 2)).nextCursor)
            val first = api.products(ProductQuery(q = "키보드", size = 1))
            assertNotNull(first.nextCursor)
            assertNull(api.products(ProductQuery(q = "키보드", size = 1, cursor = first.nextCursor)).nextCursor)
        }

    @Test
    fun wrongSizeQueryOrCursorIsInvalidRequest() =
        runTest {
            val api = DemoFixture(user = DemoFixture.ADMIN).api
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.products(ProductQuery(size = 0)) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.products(ProductQuery(size = 51)) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.products(ProductQuery(q = "가".repeat(51))) }
            assertEquals(emptyList(), api.products(ProductQuery(q = "가".repeat(50))).items)
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.products(ProductQuery(cursor = "nonsense")) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.products(ProductQuery(cursor = "1~X")) }
            assertApiError(ApiErrorCode.CATEGORY_NOT_FOUND) { api.products(ProductQuery(categoryId = "C9999", q = "사과")) }
        }

    @Test
    fun imageUrlTravelsFromProductToCartLineAndOrderLine() =
        runTest {
            val demo = DemoFixture(user = DemoFixture.ADMIN)
            val apple = demo.api.product(APPLE)
            assertEquals("/images/products/fruit.svg", apple.imageUrl)
            assertNull(demo.api.allProducts().first { it.name == "유리 밀폐 용기 6종" }.imageUrl)

            assertEquals(apple.imageUrl, demo.api.setCartLine(APPLE, 1).lines.single().imageUrl)
            val placed = demo.api.placeOrder("image-order", ADDRESS)
            assertEquals(apple.imageUrl, demo.api.order(placed.orderId).lines.single().imageUrl)
        }

    @Test
    fun imageUrlMustBeAbsoluteUrlOrRootedPath() =
        runTest {
            val api = DemoFixture(user = DemoFixture.ADMIN).api
            assertEquals("https://example.com/a.webp", api.createProduct(APPLE_PEAR, "그림 있는 사과", "", 1_000, "https://example.com/a.webp").imageUrl)
            assertNull(api.createProduct(APPLE_PEAR, "그림 없는 사과", "", 1_000).imageUrl)
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.createProduct(APPLE_PEAR, "상대 경로", "", 1_000, "a.webp") }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.createProduct(APPLE_PEAR, "빈 주소", "", 1_000, "") }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.createProduct(APPLE_PEAR, "공백 주소", "", 1_000, "/a b.webp") }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.createProduct(APPLE_PEAR, "긴 주소", "", 1_000, "/" + "a".repeat(2_048)) }
        }
}
