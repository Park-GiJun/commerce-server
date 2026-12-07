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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class CatalogTest {
    private val demo = DemoFixture(user = DemoFixture.ADMIN)
    private val api = demo.api

    private fun List<Category>.flatten(): List<Category> = flatMap { listOf(it) + it.children.flatten() }

    @Test
    fun publicTreeHasThreeDepthsAndHidesInactive() =
        runTest {
            val tree = api.categories()
            val all = tree.flatten()
            assertTrue(tree.all { it.depth == 1 && it.parentId == null })
            assertEquals(setOf(1, 2, 3), all.map { it.depth }.toSet())
            assertTrue(all.all { it.status == CategoryStatus.ACTIVE })
            assertTrue(all.filter { it.depth == 3 }.all { it.children.isEmpty() })
            assertFalse(all.any { it.categoryId == CLOSED_LARGE || it.categoryId == CLOSED_LEAF })

            val adminAll = api.adminCategories().flatten()
            assertEquals(CategoryStatus.INACTIVE, adminAll.first { it.categoryId == CLOSED_LEAF }.status)
            assertEquals(all.size + 3, adminAll.size)
        }

    @Test
    fun productsArePublishedOnlyAndNeedNoLogin() =
        runTest {
            demo.user = null
            val products = api.allProducts()
            assertEquals(PUBLISHED_COUNT, products.size)
            assertTrue(products.all { it.status == ProductStatus.PUBLISHED })
            assertEquals("P0001", api.product(APPLE).productId)
            assertApiError(ApiErrorCode.PRODUCT_NOT_FOUND) { api.product(DRAFT) }
            assertApiError(ApiErrorCode.PRODUCT_NOT_FOUND) { api.product("P9999") }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.product("nope") }
            assertTrue(api.categories().isNotEmpty())
        }

    @Test
    fun categoryFilterCoversEveryLeafBelow() =
        runTest {
            assertEquals(listOf(APPLE, PEAR, "P0018"), api.allProducts(APPLE_PEAR).map { it.productId })
            assertEquals(listOf("P0001", "P0002", "P0003", "P0004", "P0018", "P0019", "P0020"), api.allProducts(FRUIT).map { it.productId })
            assertEquals(14, api.allProducts(FOOD).size)
            assertTrue(api.allProducts(FOOD).all { it.categoryId in setOf(APPLE_PEAR, CITRUS, "C0006", "C0007") })
        }

    @Test
    fun inactiveCategoryIsNotFoundInPublicFilterButItsProductStaysOnSale() =
        runTest {
            assertApiError(ApiErrorCode.CATEGORY_NOT_FOUND) { api.allProducts(CLOSED_LEAF) }
            assertApiError(ApiErrorCode.CATEGORY_NOT_FOUND) { api.allProducts(CLOSED_LARGE) }
            assertApiError(ApiErrorCode.CATEGORY_NOT_FOUND) { api.allProducts("C9999") }
            assertEquals(ProductStatus.PUBLISHED, api.product(IN_CLOSED_CATEGORY).status)
            assertTrue(api.allProducts().any { it.productId == IN_CLOSED_CATEGORY })
            assertEquals(1, api.setCartLine(IN_CLOSED_CATEGORY, 1).lines.size)
        }

    @Test
    fun categoryIsCreatedUnderActiveParentUpToDepthThree() =
        runTest {
            val large = api.createCategory("  도서  ")
            assertEquals("도서", large.name)
            assertEquals(1, large.depth)
            val middle = api.createCategory("소설", large.categoryId)
            val small = api.createCategory("추리", middle.categoryId)
            assertEquals(3, small.depth)
            assertEquals(middle.categoryId, small.parentId)

            assertApiError(ApiErrorCode.CATEGORY_DEPTH_EXCEEDED) { api.createCategory("더 아래", small.categoryId) }
            assertApiError(ApiErrorCode.CATEGORY_NOT_FOUND) { api.createCategory("없는 상위", "C9999") }
            assertApiError(ApiErrorCode.CATEGORY_INACTIVE) { api.createCategory("닫힌 상위", CLOSED_LARGE) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.createCategory("   ") }
        }

    @Test
    fun categoryNameIsUniqueUnderSameParentEvenWhenInactive() =
        runTest {
            assertApiError(ApiErrorCode.CATEGORY_NAME_DUPLICATED) { api.createCategory("식품") }
            assertApiError(ApiErrorCode.CATEGORY_NAME_DUPLICATED) { api.createCategory(" 과일 ", FOOD) }
            assertApiError(ApiErrorCode.CATEGORY_NAME_DUPLICATED) { api.createCategory("시즌 기획") }
            assertEquals("과일", api.createCategory("과일", "C0008").name)

            assertApiError(ApiErrorCode.CATEGORY_NAME_DUPLICATED) { api.renameCategory(APPLE_PEAR, "감귤") }
            assertEquals("사과 · 배", api.renameCategory(APPLE_PEAR, "사과 · 배").name)
            assertEquals("사과", api.renameCategory(APPLE_PEAR, "사과").name)
            assertApiError(ApiErrorCode.CATEGORY_INACTIVE) { api.renameCategory(CLOSED_LEAF, "다른 이름") }
        }

    @Test
    fun deactivationGoesBottomUpAndRepeatsAsNoOp() =
        runTest {
            assertApiError(ApiErrorCode.CATEGORY_HAS_ACTIVE_CHILDREN) { api.deactivateCategory(FRUIT) }
            assertEquals(CategoryStatus.INACTIVE, api.deactivateCategory(APPLE_PEAR).status)
            assertApiError(ApiErrorCode.CATEGORY_HAS_ACTIVE_CHILDREN) { api.deactivateCategory(FRUIT) }
            api.deactivateCategory(CITRUS)
            assertEquals(CategoryStatus.INACTIVE, api.deactivateCategory(FRUIT).status)
            assertEquals(CategoryStatus.INACTIVE, api.deactivateCategory(FRUIT).status)
            assertApiError(ApiErrorCode.CATEGORY_NOT_FOUND) { api.allProducts(FRUIT) }
            assertEquals(7, api.allProducts(FOOD).size)
            assertEquals(PUBLISHED_COUNT, api.allProducts().size)
        }

    @Test
    fun productIsRegisteredAsDraftOnActiveLeafOnly() =
        runTest {
            val created = api.createProduct(APPLE_PEAR, " 홍로 사과 2kg ", "새콤한 사과", 12_000)
            assertEquals(ProductStatus.DRAFT, created.status)
            assertEquals("홍로 사과 2kg", created.name)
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

    @Test
    fun publishMakesProductVisibleWithZeroStock() =
        runTest {
            assertApiError(ApiErrorCode.PRODUCT_NOT_FOUND) { api.stock(DRAFT) }
            assertApiError(ApiErrorCode.PRODUCT_NOT_FOUND) { api.receiveStock("r-1", DRAFT, 5) }
            assertStatusError(ApiException.NOT_FOUND) { api.setCartLine(DRAFT, 1) }

            assertEquals(ProductStatus.PUBLISHED, api.publishProduct(DRAFT).status)
            assertEquals(ProductStatus.PUBLISHED, api.publishProduct(DRAFT).status)
            assertEquals(DRAFT, api.product(DRAFT).productId)
            assertEquals(0, demo.available(DRAFT))
            assertEquals(0, demo.reserved(DRAFT))
            assertApiError(ApiErrorCode.PRODUCT_NOT_FOUND) { api.publishProduct("P9999") }
        }

    @Test
    fun draftInCategoryClosedBeforePublishCannotBePublished() =
        runTest {
            val large = api.createCategory("도서")
            val middle = api.createCategory("소설", large.categoryId)
            val small = api.createCategory("추리", middle.categoryId)
            val draft = api.createProduct(small.categoryId, "추리 소설", "", 9_000)
            api.deactivateCategory(small.categoryId)
            assertApiError(ApiErrorCode.CATEGORY_INACTIVE) { api.publishProduct(draft.productId) }
        }

    @Test
    fun receiptAddsToAvailableOncePerKey() =
        runTest {
            assertEquals(45, api.receiveStock("r-1", APPLE, 5).availableQuantity)
            assertEquals(45, api.receiveStock("r-1", APPLE, 5).availableQuantity)
            assertApiError(ApiErrorCode.IDEMPOTENCY_KEY_REUSED) { api.receiveStock("r-1", APPLE, 6) }
            assertEquals(50, api.receiveStock("r-2", APPLE, 5).availableQuantity)
            assertEquals(30, api.receiveStock("r-1", PEAR, 5).availableQuantity)
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.receiveStock("r-3", APPLE, 0) }
        }

    @Test
    fun adminCallsNeedLogin() =
        runTest {
            demo.user = null
            assertStatusError(ApiException.UNAUTHORIZED) { api.adminCategories() }
            assertStatusError(ApiException.UNAUTHORIZED) { api.createCategory("도서") }
            assertStatusError(ApiException.UNAUTHORIZED) { api.stock(APPLE) }
            assertStatusError(ApiException.UNAUTHORIZED) { api.adminProducts() }
            assertStatusError(ApiException.UNAUTHORIZED) { api.adminShipments() }
        }

    @Test
    fun adminCallsAreForbiddenToMembers() =
        runTest {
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
            assertEquals(UserRole.ADMIN, DemoAccounts.roleOf(" Admin@Example.com "))
            assertEquals(UserRole.USER, DemoAccounts.roleOf(DemoFixture.BUYER))
        }

    @Test
    fun adminProductListIncludesDraftsNewestFirstAndPagesByCursor() =
        runTest {
            val all = mutableListOf<String>()
            var cursor: String? = null
            do {
                val page = api.adminProducts(AdminProductQuery(cursor = cursor, size = 10))
                all += page.items.map { it.productId }
                cursor = page.nextCursor
            } while (cursor != null)
            assertEquals(PUBLISHED_COUNT + 1, all.size)
            assertEquals(all.sortedDescending(), all)
            assertEquals(all.size, all.toSet().size)

            assertEquals(listOf(DRAFT), api.adminProducts(AdminProductQuery(ProductStatus.DRAFT)).items.map { it.productId })
            assertEquals(CommerceRules.PAGE_SIZE_DEFAULT, api.adminProducts(AdminProductQuery(ProductStatus.PUBLISHED)).items.size)

            demo.advance(DemoFixture.MINUTE)
            val late = api.createProduct(APPLE_PEAR, "방금 등록한 상품", "", 1_000)
            assertEquals(late.productId, api.adminProducts().items.first().productId)
            api.publishProduct(late.productId)
            assertEquals(listOf(DRAFT), api.adminProducts(AdminProductQuery(ProductStatus.DRAFT)).items.map { it.productId })

            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.adminProducts(AdminProductQuery(size = 0)) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.adminProducts(AdminProductQuery(size = 51)) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.adminProducts(AdminProductQuery(cursor = "nowhere")) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.adminProducts(AdminProductQuery(cursor = "12~C0001")) }
        }
}
