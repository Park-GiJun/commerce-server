package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.CategoryStatus
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.ProductSort
import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.core.model.ProductQuery
import com.gijun.commerce.client.core.platform.InMemoryKeyValueStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class SeedCatalogTest {
    private val larges = SeedCatalog.CATEGORIES
    private val middles = larges.flatMap { it.children }
    private val leaves = middles.flatMap { it.children }
    private val products = leaves.flatMap { it.products }
    private val state = DemoSeed.state(START)

    @Test
    fun treeIsThreeLevelsAndOnlyLeavesCarryProducts() {
        assertTrue(larges.isNotEmpty() && middles.isNotEmpty() && leaves.isNotEmpty())
        assertTrue((larges + middles).all { it.products.isEmpty() && it.children.isNotEmpty() })
        assertTrue(leaves.all { it.children.isEmpty() && it.products.isNotEmpty() })
        assertTrue((larges + middles + leaves).all { CommerceRules.isCategoryName(it.name) && it.name == it.name.trim() })
        assertEquals(larges.size, larges.map { it.name }.toSet().size)
        assertTrue((larges + middles).all { parent -> parent.children.size == parent.children.map { it.name }.toSet().size })
    }

    @Test
    fun productsFollowTheSalesRules() {
        assertEquals(products.size, products.map { it.slug }.toSet().size)
        assertEquals(products.size, products.map { it.name }.toSet().size)
        products.forEach { product ->
            assertTrue(SLUG.matches(product.slug), product.slug)
            assertTrue(CommerceRules.isProductName(product.name) && product.name == product.name.trim(), product.slug)
            assertTrue(CommerceRules.isProductDescription(product.description), product.slug)
            assertTrue(product.price > 0 && product.stock >= 0, product.slug)
            assertTrue(product.imageUrl == null || product.imageUrl == "/images/products/${product.slug}.webp", product.slug)
            assertTrue(product.imageUrl?.let { CommerceRules.isImageUrl(it) } ?: true, product.slug)
        }
        assertTrue(products.any { it.price < CommerceRules.FREE_SHIPPING_THRESHOLD })
        assertTrue(products.any { it.price >= CommerceRules.FREE_SHIPPING_THRESHOLD })
        assertTrue(products.any { !it.published })
        assertTrue(products.any { it.published && it.stock == 0L })
        assertTrue(products.any { it.imageUrl == null })
    }

    @Test
    fun seedStateHoldsEveryCategoryProductAndStock() {
        assertEquals(larges.size + middles.size + leaves.size, state.categories.size)
        assertTrue(state.categories.all { it.status == CategoryStatus.ACTIVE })
        assertEquals(products.size, state.products.size)
        assertEquals(products.count { it.published }, state.products.count { it.status == ProductStatus.PUBLISHED })
        assertEquals(products.count { it.published }, state.stocks.size)
        products.forEach { seeded ->
            val stored = state.products.single { it.name == seeded.name }
            assertEquals(seeded.price, stored.price)
            assertEquals(seeded.description, stored.description)
            assertEquals(seeded.imageUrl, stored.imageUrl)
            val leaf = leaves.single { seeded in it.products }
            assertEquals(leaf.name, state.categories.single { it.categoryId == stored.categoryId }.name)
            if (seeded.published) {
                assertEquals(seeded.stock, state.stocks.single { it.productId == stored.productId }.availableQuantity)
            } else {
                assertNull(state.stocks.firstOrNull { it.productId == stored.productId })
            }
        }
    }

    @Test
    fun productsAreShelvedOneRoundPerLeafSoTheFirstPageMixesCategories() =
        runTest {
            val firstRound = state.products.take(leaves.size)
            assertEquals(leaves.map { it.products.first().name }, firstRound.map { it.name })

            val api = DemoCommerceApi(InMemoryKeyValueStore(), { START }) { null }
            val latest = api.products(ProductQuery(sort = ProductSort.LATEST)).items
            assertEquals(CommerceRules.PAGE_SIZE_DEFAULT, latest.size)
            assertEquals(latest.size, latest.map { it.categoryId }.toSet().size)
        }

    private companion object {
        const val START = 1_800_000_000_000L
        val SLUG = Regex("^[a-z0-9]+(-[a-z0-9]+)*$")
    }
}
