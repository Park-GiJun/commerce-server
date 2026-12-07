package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.ProductSort
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.nav.ListParams
import com.gijun.commerce.client.core.nav.MenuItem
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.CartRules
import com.gijun.commerce.client.core.rule.OrderAmounts
import com.gijun.commerce.client.core.text.ProductSortText
import com.gijun.commerce.client.core.text.SalesText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CatalogCartTest {
    private val apple = Category("C0003", "사과 · 배", 3)
    private val citrus = Category("C0004", "감귤", 3)
    private val fruit = Category("C0002", "과일", 2, listOf(apple, citrus))
    private val drink = Category("C0005", "음료", 2)
    private val food = Category("C0001", "식품", 1, listOf(fruit, drink))
    private val living = Category("C0008", "생활", 1)
    private val tree = listOf(food, living)

    @Test
    fun pathRunsFromLargeCategoryDownToTheOneAsked() {
        assertEquals(listOf(food), CategoryTree.path(tree, "C0001"))
        assertEquals(listOf(food, fruit, citrus), CategoryTree.path(tree, "C0004"))
        assertEquals(emptyList(), CategoryTree.path(tree, "C9999"))
        assertEquals(emptyList(), CategoryTree.path(emptyList(), "C0001"))
    }

    @Test
    fun narrowingOffersChildrenAndFallsBackToSiblingsAtALeaf() {
        assertEquals(tree, CategoryTree.narrowing(tree, emptyList()))
        assertEquals(listOf(fruit, drink), CategoryTree.narrowing(tree, listOf(food)))
        assertEquals(listOf(apple, citrus), CategoryTree.narrowing(tree, listOf(food, fruit)))
        assertEquals(listOf(apple, citrus), CategoryTree.narrowing(tree, listOf(food, fruit, citrus)))
        assertEquals(tree, CategoryTree.narrowing(tree, listOf(living)))
    }

    @Test
    fun categoryRouteParsesAndKeepsProductsMenuActive() {
        assertEquals(Route.Category("C0004"), Route.parse("/categories/C0004"))
        assertEquals(Route.Category("C0004"), Route.parse(Route.categoryUrl("C0004")))
        assertEquals(Route.NotFound("/categories/P0001"), Route.parse("/categories/P0001"))
        assertEquals(Route.NotFound("/categories"), Route.parse("/categories/"))
        assertFalse(Route.Category("C0004").requiresLogin)
        assertTrue(MenuItem.PRODUCTS.isActive(Route.Category("C0004")))
    }

    @Test
    fun listParamsRoundTripThroughTheAddressBar() {
        assertEquals("", ListParams().toSearch())
        assertEquals("?q=%ED%82%A4%EB%B3%B4%EB%93%9C", ListParams.of(" 키보드 ").toSearch())
        assertEquals("?sort=PRICE_ASC", ListParams(sort = ProductSort.PRICE_ASC).toSearch())
        val both = ListParams.of("사과 & 배 100%", ProductSort.PRICE_DESC)
        assertEquals(both, ListParams.parse(both.toSearch()))
        assertEquals(ListParams.of("무선 마우스"), ListParams.parse("?q=%EB%AC%B4%EC%84%A0+%EB%A7%88%EC%9A%B0%EC%8A%A4"))
        assertEquals(ListParams(), ListParams.parse(""))
        assertEquals(ListParams(), ListParams.parse("?q=%20&sort=popular&x"))
        assertEquals("100%", ListParams.parse("?q=100%").q)
        assertEquals(50, ListParams.of("가".repeat(80)).q?.length)
        assertEquals(listOf("최신순", "낮은 가격순", "높은 가격순"), ProductSort.entries.map { ProductSortText.of(it) })
    }

    @Test
    fun addingToCartSumsWithWhatIsThereAndStopsAtNinetyNine() {
        assertEquals(3, CartRules.quantityAfterAdd(0, 3))
        assertEquals(5, CartRules.quantityAfterAdd(2, 3))
        assertEquals(99, CartRules.quantityAfterAdd(98, 1))
        assertEquals(99, CartRules.quantityAfterAdd(98, 5))
        assertEquals(99, CartRules.quantityAfterAdd(99, 99))
        assertFailsWith<IllegalArgumentException> { CartRules.quantityAfterAdd(0, 0) }
        assertFailsWith<IllegalArgumentException> { CartRules.quantityAfterAdd(0, 100) }
        assertFailsWith<IllegalArgumentException> { CartRules.quantityAfterAdd(-1, 1) }
    }

    @Test
    fun remainingAmountUntilFreeShippingNeverGoesBelowZero() {
        assertEquals(50_000, OrderAmounts.untilFreeShipping(0))
        assertEquals(1, OrderAmounts.untilFreeShipping(49_999))
        assertEquals(0, OrderAmounts.untilFreeShipping(50_000))
        assertEquals(0, OrderAmounts.untilFreeShipping(198_000))
    }

    @Test
    fun salesTextSpellsTheRulesWithContractValues() {
        assertEquals("배송비 3,000원", SalesText.shippingFee(49_999))
        assertEquals(SalesText.FREE_SHIPPING, SalesText.shippingFee(50_000))
        assertEquals("5,100원을 더 담으면 배송비가 없습니다", SalesText.untilFreeShipping(44_900))
        assertEquals("배송비가 없는 주문입니다", SalesText.untilFreeShipping(50_000))
        assertEquals("3 / 20줄", SalesText.lineCount(3))
        assertEquals("상품당 한 줄, 수량 1~99개, 20줄까지 담습니다", SalesText.cartLimits)
        assertEquals("주문 상품 금액이 50,000원 이상이면 배송비가 없고, 아니면 3,000원입니다", SalesText.shippingRule)
        assertEquals("장바구니에 담았습니다. 이 상품은 지금 4개입니다", SalesText.added(4, capped = false))
        assertEquals("한 상품은 99개까지 담을 수 있어 99개로 맞췄습니다", SalesText.added(99, capped = true))
    }
}
