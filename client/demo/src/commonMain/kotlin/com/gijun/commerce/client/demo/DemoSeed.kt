package com.gijun.commerce.client.demo

import kotlinx.serialization.Serializable

@Serializable
internal data class SeedCategory(
    val name: String,
    val children: List<SeedCategory> = emptyList(),
    val products: List<SeedProduct> = emptyList(),
)

@Serializable
internal data class SeedProduct(
    val slug: String,
    val name: String,
    val description: String,
    val price: Long,
    val stock: Long,
    val published: Boolean,
    val imageUrl: String?,
)

internal object DemoSeed {
    private const val RECEIPT_KEY_PREFIX = "seed-"

    fun state(now: Long): DemoState = state(SeedCatalog.CATEGORIES, now)

    fun state(
        categories: List<SeedCategory>,
        now: Long,
    ): DemoState {
        var state = DemoState()
        val shelves = mutableListOf<Pair<String, List<SeedProduct>>>()

        fun plant(
            node: SeedCategory,
            parentId: String?,
        ) {
            val created = state.createCategory(node.name, parentId, now).also { state = it.state }.value
            if (node.products.isNotEmpty()) shelves += created.categoryId to node.products
            node.children.forEach { plant(it, created.categoryId) }
        }
        categories.forEach { plant(it, null) }

        val rounds = shelves.maxOfOrNull { it.second.size } ?: 0
        for (round in 0 until rounds) {
            shelves.forEach { (categoryId, products) ->
                products.getOrNull(round)?.let { state = state.shelve(categoryId, it, now) }
            }
        }
        return state
    }

    private fun DemoState.shelve(
        categoryId: String,
        item: SeedProduct,
        now: Long,
    ): DemoState {
        val created = createProduct(categoryId, item.name, item.description, item.price, item.imageUrl, now)
        if (!item.published) return created.state
        val published = created.state.publishProduct(created.value.productId, now).state
        if (item.stock <= 0) return published
        return published.receiveStock(RECEIPT_KEY_PREFIX + item.slug, created.value.productId, item.stock).state
    }
}
