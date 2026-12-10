package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CategoryStatus
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.contract.UserRole
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.model.AdminProductQuery
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE_PEAR
import com.gijun.commerce.client.demo.DemoFixture.Companion.CITRUS
import com.gijun.commerce.client.demo.DemoFixture.Companion.CLOSED_LARGE
import com.gijun.commerce.client.demo.DemoFixture.Companion.CLOSED_LEAF
import com.gijun.commerce.client.demo.DemoFixture.Companion.DRAFT
import com.gijun.commerce.client.demo.DemoFixture.Companion.FOOD
import com.gijun.commerce.client.demo.DemoFixture.Companion.FRUIT
import com.gijun.commerce.client.demo.DemoFixture.Companion.IN_CLOSED_CATEGORY
import com.gijun.commerce.client.demo.DemoFixture.Companion.PEAR
import com.gijun.commerce.client.demo.DemoFixture.Companion.PUBLISHED_COUNT
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class CatalogTest : FunSpec() {
    private val demo = DemoFixture(user = DemoFixture.ADMIN)
    private val api = demo.api

    private fun List<Category>.flatten(): List<Category> = flatMap { listOf(it) + it.children.flatten() }

    init {
        isolationMode = IsolationMode.InstancePerRoot

        test("공개 분류 나무는 세 단계이고 비활성 분류를 감춘다") {
            val tree = api.categories()
            val all = tree.flatten()
            tree.all { it.depth == 1 && it.parentId == null } shouldBe true
            all.map { it.depth }.toSet() shouldBe setOf(1, 2, 3)
            all.all { it.status == CategoryStatus.ACTIVE } shouldBe true
            all.filter { it.depth == 3 }.all { it.children.isEmpty() } shouldBe true
            all.any { it.categoryId == CLOSED_LARGE || it.categoryId == CLOSED_LEAF } shouldBe false

            val adminAll = api.adminCategories().flatten()
            adminAll.first { it.categoryId == CLOSED_LEAF }.status shouldBe CategoryStatus.INACTIVE
            adminAll.size shouldBe all.size + 3
        }

        test("상품 목록은 공개된 것만이고 로그인이 필요 없다") {
            demo.user = null
            val products = api.allProducts()
            products.size shouldBe PUBLISHED_COUNT
            products.all { it.status == ProductStatus.PUBLISHED } shouldBe true
            api.product(APPLE).productId shouldBe "P0001"
            assertApiError(ApiErrorCode.PRODUCT_NOT_FOUND) { api.product(DRAFT) }
            assertApiError(ApiErrorCode.PRODUCT_NOT_FOUND) { api.product("P9999") }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.product("nope") }
            api.categories().isNotEmpty() shouldBe true
        }

        test("분류 조건은 아래의 모든 소분류를 포함한다") {
            api.allProducts(APPLE_PEAR).map { it.productId } shouldBe listOf(APPLE, PEAR, "P0018")
            api.allProducts(FRUIT).map { it.productId } shouldBe listOf("P0001", "P0002", "P0003", "P0004", "P0018", "P0019", "P0020")
            api.allProducts(FOOD).size shouldBe 14
            api.allProducts(FOOD).all { it.categoryId in setOf(APPLE_PEAR, CITRUS, "C0006", "C0007") } shouldBe true
        }

        test("비활성 분류는 공개 조건에서 찾을 수 없지만 그 상품은 계속 팔린다") {
            assertApiError(ApiErrorCode.CATEGORY_NOT_FOUND) { api.allProducts(CLOSED_LEAF) }
            assertApiError(ApiErrorCode.CATEGORY_NOT_FOUND) { api.allProducts(CLOSED_LARGE) }
            assertApiError(ApiErrorCode.CATEGORY_NOT_FOUND) { api.allProducts("C9999") }
            api.product(IN_CLOSED_CATEGORY).status shouldBe ProductStatus.PUBLISHED
            api.allProducts().any { it.productId == IN_CLOSED_CATEGORY } shouldBe true
            api.setCartLine(IN_CLOSED_CATEGORY, 1).lines.size shouldBe 1
        }

        test("분류는 활성 상위 분류 아래에 세 단계까지 만든다") {
            val large = api.createCategory("  도서  ")
            large.name shouldBe "도서"
            large.depth shouldBe 1
            val middle = api.createCategory("소설", large.categoryId)
            val small = api.createCategory("추리", middle.categoryId)
            small.depth shouldBe 3
            small.parentId shouldBe middle.categoryId

            assertApiError(ApiErrorCode.CATEGORY_DEPTH_EXCEEDED) { api.createCategory("더 아래", small.categoryId) }
            assertApiError(ApiErrorCode.CATEGORY_NOT_FOUND) { api.createCategory("없는 상위", "C9999") }
            assertApiError(ApiErrorCode.CATEGORY_INACTIVE) { api.createCategory("닫힌 상위", CLOSED_LARGE) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.createCategory("   ") }
        }

        test("분류 이름은 비활성까지 넣어 같은 상위 분류 아래에서 하나뿐이다") {
            assertApiError(ApiErrorCode.CATEGORY_NAME_DUPLICATED) { api.createCategory("식품") }
            assertApiError(ApiErrorCode.CATEGORY_NAME_DUPLICATED) { api.createCategory(" 과일 ", FOOD) }
            assertApiError(ApiErrorCode.CATEGORY_NAME_DUPLICATED) { api.createCategory("시즌 기획") }
            api.createCategory("과일", "C0008").name shouldBe "과일"

            assertApiError(ApiErrorCode.CATEGORY_NAME_DUPLICATED) { api.renameCategory(APPLE_PEAR, "감귤") }
            api.renameCategory(APPLE_PEAR, "사과 · 배").name shouldBe "사과 · 배"
            api.renameCategory(APPLE_PEAR, "사과").name shouldBe "사과"
            assertApiError(ApiErrorCode.CATEGORY_INACTIVE) { api.renameCategory(CLOSED_LEAF, "다른 이름") }
        }

        test("비활성화는 아래에서 위로 하고 다시 해도 그대로다") {
            assertApiError(ApiErrorCode.CATEGORY_HAS_ACTIVE_CHILDREN) { api.deactivateCategory(FRUIT) }
            api.deactivateCategory(APPLE_PEAR).status shouldBe CategoryStatus.INACTIVE
            assertApiError(ApiErrorCode.CATEGORY_HAS_ACTIVE_CHILDREN) { api.deactivateCategory(FRUIT) }
            api.deactivateCategory(CITRUS)
            api.deactivateCategory(FRUIT).status shouldBe CategoryStatus.INACTIVE
            api.deactivateCategory(FRUIT).status shouldBe CategoryStatus.INACTIVE
            assertApiError(ApiErrorCode.CATEGORY_NOT_FOUND) { api.allProducts(FRUIT) }
            api.allProducts(FOOD).size shouldBe 7
            api.allProducts().size shouldBe PUBLISHED_COUNT
        }

        test("상품은 활성 소분류에만 DRAFT 로 등록된다") {
            val created = api.createProduct(APPLE_PEAR, " 홍로 사과 2kg ", "새콤한 사과", 12_000)
            created.status shouldBe ProductStatus.DRAFT
            created.name shouldBe "홍로 사과 2kg"
            assertApiError(ApiErrorCode.PRODUCT_NOT_FOUND) { api.product(created.productId) }

            assertApiError(ApiErrorCode.CATEGORY_NOT_LEAF) { api.createProduct(FRUIT, "중분류 상품", "", 1_000) }
            assertApiError(ApiErrorCode.CATEGORY_NOT_LEAF) { api.createProduct(FOOD, "대분류 상품", "", 1_000) }
            assertApiError(ApiErrorCode.CATEGORY_INACTIVE) { api.createProduct(CLOSED_LEAF, "닫힌 분류 상품", "", 1_000) }
            assertApiError(ApiErrorCode.CATEGORY_NOT_FOUND) { api.createProduct("C9999", "없는 분류 상품", "", 1_000) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.createProduct(APPLE_PEAR, "공짜", "", 0) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.createProduct(APPLE_PEAR, " ", "", 1_000) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.createProduct(APPLE_PEAR, "가".repeat(101), "", 1_000) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.createProduct(APPLE_PEAR, "설명이 긴 상품", "가".repeat(1_001), 1_000) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.createCategory("가".repeat(31)) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.renameCategory(APPLE_PEAR, "가".repeat(31)) }
        }

        test("공개하면 재고가 0 이어도 상품이 보인다") {
            assertApiError(ApiErrorCode.PRODUCT_NOT_FOUND) { api.stock(DRAFT) }
            assertApiError(ApiErrorCode.PRODUCT_NOT_FOUND) { api.receiveStock("r-1", DRAFT, 5) }
            assertStatusError(ApiException.NOT_FOUND) { api.setCartLine(DRAFT, 1) }

            api.publishProduct(DRAFT).status shouldBe ProductStatus.PUBLISHED
            api.publishProduct(DRAFT).status shouldBe ProductStatus.PUBLISHED
            api.product(DRAFT).productId shouldBe DRAFT
            demo.available(DRAFT) shouldBe 0
            demo.reserved(DRAFT) shouldBe 0
            assertApiError(ApiErrorCode.PRODUCT_NOT_FOUND) { api.publishProduct("P9999") }
        }

        test("공개 전에 분류가 비활성이 된 DRAFT 는 공개할 수 없다") {
            val large = api.createCategory("도서")
            val middle = api.createCategory("소설", large.categoryId)
            val small = api.createCategory("추리", middle.categoryId)
            val draft = api.createProduct(small.categoryId, "추리 소설", "", 9_000)
            api.deactivateCategory(small.categoryId)
            assertApiError(ApiErrorCode.CATEGORY_INACTIVE) { api.publishProduct(draft.productId) }
        }

        test("입고는 멱등 키마다 한 번만 가용 재고에 더한다") {
            api.receiveStock("r-1", APPLE, 5).availableQuantity shouldBe 45
            api.receiveStock("r-1", APPLE, 5).availableQuantity shouldBe 45
            assertApiError(ApiErrorCode.IDEMPOTENCY_KEY_REUSED) { api.receiveStock("r-1", APPLE, 6) }
            api.receiveStock("r-2", APPLE, 5).availableQuantity shouldBe 50
            api.receiveStock("r-1", PEAR, 5).availableQuantity shouldBe 30
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.receiveStock("r-3", APPLE, 0) }
        }

        test("관리자 호출은 로그인이 필요하다") {
            demo.user = null
            assertStatusError(ApiException.UNAUTHORIZED) { api.adminCategories() }
            assertStatusError(ApiException.UNAUTHORIZED) { api.createCategory("도서") }
            assertStatusError(ApiException.UNAUTHORIZED) { api.stock(APPLE) }
            assertStatusError(ApiException.UNAUTHORIZED) { api.adminProducts() }
            assertStatusError(ApiException.UNAUTHORIZED) { api.adminShipments() }
        }

        test("관리자 호출은 회원에게 금지다") {
            demo.user = DemoFixture.BUYER
            assertStatusError(ApiException.FORBIDDEN) { api.adminCategories() }
            assertStatusError(ApiException.FORBIDDEN) { api.createCategory("도서") }
            assertStatusError(ApiException.FORBIDDEN) { api.renameCategory(FOOD, "먹거리") }
            assertStatusError(ApiException.FORBIDDEN) { api.deactivateCategory(APPLE_PEAR) }
            assertStatusError(ApiException.FORBIDDEN) { api.createProduct(APPLE_PEAR, "몰래 등록", "", 1_000) }
            assertStatusError(ApiException.FORBIDDEN) { api.publishProduct(DRAFT) }
            assertStatusError(ApiException.FORBIDDEN) { api.adminProducts() }
            assertStatusError(ApiException.FORBIDDEN) { api.receiveStock("r-9", APPLE, 1) }
            assertStatusError(ApiException.FORBIDDEN) { api.stock(APPLE) }
            assertStatusError(ApiException.FORBIDDEN) { api.adminShipments() }
            assertStatusError(ApiException.FORBIDDEN) { api.shipShipment("no-such-shipment", "1") }
            assertStatusError(ApiException.FORBIDDEN) { api.deliverShipment("no-such-shipment") }
            DemoAccounts.roleOf(" Admin@Example.com ") shouldBe UserRole.ADMIN
            DemoAccounts.roleOf(DemoFixture.BUYER) shouldBe UserRole.USER
        }

        test("관리자 상품 목록은 DRAFT 를 포함해 최신순이고 커서로 넘긴다") {
            val all = mutableListOf<String>()
            var cursor: String? = null
            do {
                val page = api.adminProducts(AdminProductQuery(cursor = cursor, size = 10))
                all += page.items.map { it.productId }
                cursor = page.nextCursor
            } while (cursor != null)
            all.size shouldBe PUBLISHED_COUNT + 1
            all shouldBe all.sortedDescending()
            all.toSet().size shouldBe all.size

            api.adminProducts(AdminProductQuery(ProductStatus.DRAFT)).items.map { it.productId } shouldBe listOf(DRAFT)
            api.adminProducts(AdminProductQuery(ProductStatus.PUBLISHED)).items.size shouldBe CommerceRules.PAGE_SIZE_DEFAULT

            demo.advance(DemoFixture.MINUTE)
            val late = api.createProduct(APPLE_PEAR, "방금 등록한 상품", "", 1_000)
            api.adminProducts().items.first().productId shouldBe late.productId
            api.publishProduct(late.productId)
            api.adminProducts(AdminProductQuery(ProductStatus.DRAFT)).items.map { it.productId } shouldBe listOf(DRAFT)

            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.adminProducts(AdminProductQuery(size = 0)) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.adminProducts(AdminProductQuery(size = 51)) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.adminProducts(AdminProductQuery(cursor = "nowhere")) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.adminProducts(AdminProductQuery(cursor = "12~C0001")) }
        }
    }
}
