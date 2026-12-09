package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.CategoryStatus
import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.contract.ShipmentStatus
import com.gijun.commerce.client.contract.UserRole
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.nav.AdminProductParams
import com.gijun.commerce.client.core.nav.AdminSection
import com.gijun.commerce.client.core.nav.AdminShipmentParams
import com.gijun.commerce.client.core.nav.MenuItem
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.CategoryRules
import com.gijun.commerce.client.core.rule.ProductField
import com.gijun.commerce.client.core.rule.ProductForm
import com.gijun.commerce.client.core.rule.ProductRules
import com.gijun.commerce.client.core.rule.ShipmentRules
import com.gijun.commerce.client.core.rule.StockRules
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.ErrorText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AdminTest {
    private val leaf = Category("C0003", "사과 · 배", 3, parentId = "C0002")
    private val closedLeaf = Category("C0004", "감귤", 3, parentId = "C0002", status = CategoryStatus.INACTIVE)
    private val middle = Category("C0002", "과일", 2, listOf(leaf, closedLeaf), "C0001")
    private val tree = listOf(Category("C0001", "식품", 1, listOf(middle)))

    @Test
    fun adminSectionsHaveTheirOwnAddresses() {
        AdminSection.entries.forEach { section -> assertEquals(Route.Admin(section), Route.parse(section.url)) }
        assertEquals(Route.Admin(AdminSection.CATEGORIES), Route.parse("/admin/"))
        assertEquals(Route.Admin(AdminSection.SHIPMENTS), Route.parse("/admin/shipments?status=READY"))
        assertEquals(Route.NotFound("/admin/nowhere"), Route.parse("/admin/nowhere"))
        assertTrue(Route.Admin(AdminSection.INVENTORY).requiresAdmin)
        assertFalse(Route.Orders.requiresAdmin)
        assertEquals(AdminSection.entries.size, AdminSection.entries.map { it.label }.toSet().size)
    }

    @Test
    fun adminMenuIsVisibleToAdminsOnly() {
        assertTrue(MenuItem.ADMIN.isVisibleTo(UserRole.ADMIN))
        assertFalse(MenuItem.ADMIN.isVisibleTo(UserRole.USER))
        assertFalse(MenuItem.ADMIN.isVisibleTo(null))
        MenuItem.entries.filter { it != MenuItem.ADMIN }.forEach { assertTrue(it.isVisibleTo(null)) }
        assertEquals("관리자만 할 수 있습니다", ErrorText.of(ApiException.ofStatus(ApiException.FORBIDDEN)))
    }

    @Test
    fun adminListFiltersLiveInTheAddress() {
        assertEquals(AdminSection.PRODUCTS.url, AdminProductParams().toUrl())
        assertEquals(AdminProductParams(ProductStatus.DRAFT), AdminProductParams.parse("?status=DRAFT"))
        assertEquals("/admin/products?status=DRAFT", AdminProductParams(ProductStatus.DRAFT).toUrl())
        assertNull(AdminProductParams.parse("?status=READY").status)
        assertEquals(AdminShipmentParams(ShipmentStatus.READY), AdminShipmentParams.parse("?status=READY"))
        assertEquals("/admin/shipments?status=SHIPPED", AdminShipmentParams(ShipmentStatus.SHIPPED).toUrl())
        assertNull(AdminShipmentParams.parse("").status)
    }

    @Test
    fun categoryActionsFollowStatusAndDepth() {
        assertTrue(CategoryRules.canAddChild(tree.first()))
        assertTrue(CategoryRules.canAddChild(middle))
        assertFalse(CategoryRules.canAddChild(leaf))
        assertFalse(CategoryRules.canAddChild(middle.copy(status = CategoryStatus.INACTIVE)))
        assertTrue(CategoryRules.canRename(leaf))
        assertFalse(CategoryRules.canRename(closedLeaf))
        assertTrue(CategoryRules.canDeactivate(leaf))
        assertFalse(CategoryRules.canDeactivate(closedLeaf))
    }

    @Test
    fun categoryTreeFlattensInOrderAndOffersActiveLeaves() {
        assertEquals(listOf("C0001", "C0002", "C0003", "C0004"), CategoryTree.flatten(tree).map { it.categoryId })
        assertEquals(listOf(leaf), CategoryTree.activeLeaves(tree))
        assertEquals("식품 > 과일 > 사과 · 배", CategoryTree.pathName(tree, "C0003"))
        assertEquals("", CategoryTree.pathName(tree, "C9999"))
        assertEquals(listOf("대분류", "중분류", "소분류"), (1..3).map { AdminText.depth(it) })
        assertEquals("대분류", AdminText.childDepth(null))
        assertEquals("소분류", AdminText.childDepth(2))
    }

    @Test
    fun categoryTreeCountsWhatIsBelowIncludingInactive() {
        val root = tree.first()
        assertEquals(1, CategoryTree.countBelow(root, 2))
        assertEquals(2, CategoryTree.countBelow(root, 3))
        assertEquals(2, CategoryTree.countBelow(middle, 3))
        assertEquals(0, CategoryTree.countBelow(leaf, 3))
        assertEquals("중분류 1 · 소분류 2", AdminText.childCounts(1, 2))
        assertEquals("소분류가 없습니다", AdminText.noChildren(2))
        assertEquals("\"과일\"에 소분류 만들기", AdminText.addChildTo("과일", 2))
        assertEquals("\"과일\" 이름 변경", AdminText.actionOn("과일", AdminText.CATEGORY_RENAME))
    }

    @Test
    fun productFormNeedsLeafNamePositivePriceAndValidImageUrl() {
        val good = ProductForm("C0003", " 홍옥 사과 ", "", "12000", "")
        assertTrue(ProductRules.problems(good).isEmpty())
        assertEquals(12_000L, good.priceValue)
        assertNull(good.imageUrlValue)
        assertEquals("/a.webp", good.copy(imageUrl = " /a.webp ").imageUrlValue)
        assertEquals(ProductField.entries.toSet(), ProductRules.problems(ProductForm("", " ", "가".repeat(1_001), "0", "a.webp")))
        assertTrue(ProductRules.problems(good.copy(name = "가".repeat(100), description = "가".repeat(1_000))).isEmpty())
        assertEquals(setOf(ProductField.NAME), ProductRules.problems(good.copy(name = "가".repeat(101))))
        assertEquals("키보드", CategoryRules.name(" 키보드 "))
        assertEquals("가".repeat(30), CategoryRules.name("가".repeat(30)))
        assertNull(CategoryRules.name("가".repeat(31)))
        assertNull(CategoryRules.name("  "))
        listOf("", "abc", "-1", "0", "1.5", "99999999999999999999").forEach {
            assertEquals(setOf(ProductField.PRICE), ProductRules.problems(good.copy(price = it)), it)
        }
        assertEquals(setOf(ProductField.IMAGE_URL), ProductRules.problems(good.copy(imageUrl = "/a b.webp")))
        assertEquals(ProductField.entries.size, ProductField.entries.map { AdminText.problem(it) }.toSet().size)
    }

    @Test
    fun onlyDraftsArePublishedAndStatusesHaveTheirOwnWords() {
        assertTrue(ProductRules.canPublish(ProductStatus.DRAFT))
        assertFalse(ProductRules.canPublish(ProductStatus.PUBLISHED))
        assertNotEquals(AdminText.status(ProductStatus.DRAFT), AdminText.status(ProductStatus.PUBLISHED))
        assertNotEquals(AdminText.status(CategoryStatus.ACTIVE), AdminText.status(CategoryStatus.INACTIVE))
    }

    @Test
    fun receiptQuantityIsPositiveNumber() {
        assertEquals(10L, StockRules.receiptQuantity(" 10 "))
        listOf("", "0", "-3", "1.5", "열 개").forEach { assertNull(StockRules.receiptQuantity(it), it) }
    }

    @Test
    fun shipmentIsShippedFromReadyAndDeliveredFromShipped() {
        assertEquals(listOf(true, false, false), ShipmentStatus.entries.map { ShipmentRules.canShip(it) })
        assertEquals(listOf(false, true, false), ShipmentStatus.entries.map { ShipmentRules.canDeliver(it) })
        assertEquals("1234-5678", ShipmentRules.trackingNo(" 1234-5678 "))
        assertNull(ShipmentRules.trackingNo("  "))
        assertNull(ShipmentRules.trackingNo("ab-1234"))
        assertNull(ShipmentRules.trackingNo("1234 5678"))
        assertEquals("A".repeat(30), ShipmentRules.trackingNo("A".repeat(30)))
        assertNull(ShipmentRules.trackingNo("A".repeat(31)))
    }
}
