package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.CategoryStatus
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.ProductSort
import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.core.model.ProductQuery
import com.gijun.commerce.client.core.platform.InMemoryKeyValueStore
import io.kotest.assertions.withClue
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class SeedCatalogTest : FunSpec() {
    private val larges = SeedCatalog.CATEGORIES
    private val middles = larges.flatMap { it.children }
    private val leaves = middles.flatMap { it.children }
    private val products = leaves.flatMap { it.products }
    private val state = DemoSeed.state(START)

    init {
        isolationMode = IsolationMode.InstancePerRoot

        test("분류 나무는 세 단계이고 소분류에만 상품이 있다") {
            (larges.isNotEmpty() && middles.isNotEmpty() && leaves.isNotEmpty()) shouldBe true
            (larges + middles).all { it.products.isEmpty() && it.children.isNotEmpty() } shouldBe true
            leaves.all { it.children.isEmpty() && it.products.isNotEmpty() } shouldBe true
            (larges + middles + leaves).all { CommerceRules.isCategoryName(it.name) && it.name == it.name.trim() } shouldBe true
            larges.map { it.name }.toSet().size shouldBe larges.size
            (larges + middles).all { parent -> parent.children.size == parent.children.map { it.name }.toSet().size } shouldBe true
        }

        test("상품은 판매 규칙을 따른다") {
            products.map { it.slug }.toSet().size shouldBe products.size
            products.map { it.name }.toSet().size shouldBe products.size
            products.forEach { product ->
                withClue(product.slug) { SLUG.matches(product.slug) shouldBe true }
                withClue(product.slug) { (CommerceRules.isProductName(product.name) && product.name == product.name.trim()) shouldBe true }
                withClue(product.slug) { CommerceRules.isProductDescription(product.description) shouldBe true }
                withClue(product.slug) { (product.price > 0 && product.stock >= 0) shouldBe true }
                withClue(product.slug) { (product.imageUrl == null || product.imageUrl == "/images/products/${product.slug}.webp") shouldBe true }
                withClue(product.slug) { (product.imageUrl?.let { CommerceRules.isImageUrl(it) } ?: true) shouldBe true }
            }
            products.any { it.price < CommerceRules.FREE_SHIPPING_THRESHOLD } shouldBe true
            products.any { it.price >= CommerceRules.FREE_SHIPPING_THRESHOLD } shouldBe true
            products.any { !it.published } shouldBe true
            products.any { it.published && it.stock == 0L } shouldBe true
            products.any { it.imageUrl == null } shouldBe true
        }

        test("시드 상태에 모든 분류 · 상품 · 재고가 있다") {
            state.categories.size shouldBe larges.size + middles.size + leaves.size
            state.categories.all { it.status == CategoryStatus.ACTIVE } shouldBe true
            state.products.size shouldBe products.size
            state.products.count { it.status == ProductStatus.PUBLISHED } shouldBe products.count { it.published }
            state.stocks.size shouldBe products.count { it.published }
            products.forEach { seeded ->
                val stored = state.products.single { it.name == seeded.name }
                stored.price shouldBe seeded.price
                stored.description shouldBe seeded.description
                stored.imageUrl shouldBe seeded.imageUrl
                val leaf = leaves.single { seeded in it.products }
                state.categories.single { it.categoryId == stored.categoryId }.name shouldBe leaf.name
                if (seeded.published) {
                    state.stocks.single { it.productId == stored.productId }.availableQuantity shouldBe seeded.stock
                } else {
                    state.stocks.firstOrNull { it.productId == stored.productId } shouldBe null
                }
            }
        }

        test("상품을 소분류마다 한 바퀴씩 넣어 첫 페이지에 분류가 섞인다") {
            val firstRound = state.products.take(leaves.size)
            firstRound.map { it.name } shouldBe leaves.map { it.products.first().name }

            val api = DemoCommerceApi(InMemoryKeyValueStore(), { START }) { null }
            val latest = api.products(ProductQuery(sort = ProductSort.LATEST)).items
            latest.size shouldBe CommerceRules.PAGE_SIZE_DEFAULT
            latest.map { it.categoryId }.toSet().size shouldBe latest.size
        }
    }

    private companion object {
        const val START = 1_800_000_000_000L
        val SLUG = Regex("^[a-z0-9]+(-[a-z0-9]+)*$")
    }
}
