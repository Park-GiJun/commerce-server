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
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

class ProductSearchTest : FunSpec() {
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

    init {
        test("기본 페이지는 최신순 20개이고 커서로 나머지를 한 번씩 읽는다") {
            val api = DemoFixture(user = DemoFixture.ADMIN).api
            val pages = api.walk(ProductQuery())
            pages.map { it.size } shouldBe listOf(20, PUBLISHED_COUNT - 20)
            val ids = pages.flatten().map { it.productId }
            ids.toSet().size shouldBe PUBLISHED_COUNT
            ids shouldBe ids.sortedDescending()
        }

        test("늦게 공개된 상품이 먼저이고 같으면 상품 번호 내림차순이다") {
            val demo = DemoFixture(user = DemoFixture.ADMIN)
            demo.advance(MINUTE)
            val late = demo.api.publishProduct(demo.api.createProduct(APPLE_PEAR, "늦게 공개한 사과", "", 5_000).productId)
            val first = demo.api.products(ProductQuery(size = 3)).items.map { it.productId }
            first shouldBe listOf(late.productId, "P0032", "P0031")
        }

        test("가격 정렬은 같은 값을 페이지를 넘어 상품 번호 오름차순으로 가른다") {
            val demo = DemoFixture(user = DemoFixture.ADMIN)
            val twin = demo.api.publishProduct(demo.api.createProduct(APPLE_PEAR, "같은 값 사과", "", 18_900).productId)
            val ascending = demo.api.walk(ProductQuery(sort = ProductSort.PRICE_ASC, size = 7)).flatten()
            ascending.map { it.productId }.toSet().size shouldBe PUBLISHED_COUNT + 1
            ascending shouldBe ascending.sortedWith(compareBy<Product> { it.price }.thenBy { it.productId })
            (ascending.indexOfFirst { it.productId == APPLE } + 1 == ascending.indexOfFirst { it.productId == twin.productId }) shouldBe true

            val descending = demo.api.walk(ProductQuery(sort = ProductSort.PRICE_DESC, size = 7)).flatten()
            descending shouldBe descending.sortedWith(compareByDescending<Product> { it.price }.thenBy { it.productId })
            descending.first().price shouldBe 198_000
            descending.last().price shouldBe 9_800
        }

        test("검색은 대소문자 구분 없이 이름의 일부와 맞추고 분류 조건과 함께 쓴다") {
            val api = DemoFixture(user = DemoFixture.ADMIN).api
            api.products(ProductQuery(q = "키보드")).items.map { it.productId }.sorted() shouldBe listOf("P0012", "P0013")
            api.products(ProductQuery(q = " 사과 ")).items.map { it.productId }.sorted() shouldBe listOf("P0001", "P0018")
            api.products(ProductQuery(q = "kg")).items shouldBe api.products(ProductQuery(q = "KG")).items
            api.products(ProductQuery(q = "kg", categoryId = FOOD)).items.size shouldBe 7
            api.products(ProductQuery(q = "키보드", categoryId = FOOD)).items shouldBe emptyList()
            api.products(ProductQuery(q = "가정용")).items shouldBe emptyList()
            api.products(ProductQuery(q = "   ")).items.size shouldBe 20
            api.products(ProductQuery(q = "버티컬")).items shouldBe emptyList()
        }

        test("마지막 페이지는 커서가 없고 딱 맞게 끝나면 빈 페이지를 주지 않는다") {
            val api = DemoFixture(user = DemoFixture.ADMIN).api
            api.products(ProductQuery(q = "키보드", size = 2)).nextCursor shouldBe null
            val first = api.products(ProductQuery(q = "키보드", size = 1))
            first.nextCursor.shouldNotBeNull()
            api.products(ProductQuery(q = "키보드", size = 1, cursor = first.nextCursor)).nextCursor shouldBe null
        }

        test("잘못된 size · 검색어 · 커서는 INVALID_REQUEST 다") {
            val api = DemoFixture(user = DemoFixture.ADMIN).api
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.products(ProductQuery(size = 0)) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.products(ProductQuery(size = 51)) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.products(ProductQuery(q = "가".repeat(51))) }
            api.products(ProductQuery(q = "가".repeat(50))).items shouldBe emptyList()
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.products(ProductQuery(cursor = "nonsense")) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.products(ProductQuery(cursor = "1~X")) }
            assertApiError(ApiErrorCode.CATEGORY_NOT_FOUND) { api.products(ProductQuery(categoryId = "C9999", q = "사과")) }
        }

        test("이미지 주소는 상품에서 장바구니 줄과 주문 줄로 이어진다") {
            val demo = DemoFixture(user = DemoFixture.ADMIN)
            val apple = demo.api.product(APPLE)
            apple.imageUrl shouldBe FixtureCatalog.IMAGE
            demo.api.allProducts().first { it.name == "유리 밀폐 용기 6종" }.imageUrl shouldBe null

            demo.api.setCartLine(APPLE, 1).lines.single().imageUrl shouldBe apple.imageUrl
            val placed = demo.api.placeOrder("image-order", ADDRESS)
            demo.api.order(placed.orderId).lines.single().imageUrl shouldBe apple.imageUrl
        }

        test("이미지 주소는 절대 URL 이거나 / 로 시작하는 경로여야 한다") {
            val api = DemoFixture(user = DemoFixture.ADMIN).api
            api.createProduct(APPLE_PEAR, "그림 있는 사과", "", 1_000, "https://example.com/a.webp").imageUrl shouldBe "https://example.com/a.webp"
            api.createProduct(APPLE_PEAR, "그림 없는 사과", "", 1_000).imageUrl shouldBe null
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.createProduct(APPLE_PEAR, "상대 경로", "", 1_000, "a.webp") }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.createProduct(APPLE_PEAR, "빈 주소", "", 1_000, "") }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.createProduct(APPLE_PEAR, "공백 주소", "", 1_000, "/a b.webp") }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.createProduct(APPLE_PEAR, "긴 주소", "", 1_000, "/" + "a".repeat(2_048)) }
        }
    }
}
