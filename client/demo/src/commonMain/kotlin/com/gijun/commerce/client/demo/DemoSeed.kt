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

    class Planted(
        val state: DemoState,
        val productIds: Map<String, String>,
    )

    fun state(now: Long): DemoState = DemoDisplaySeed.arrange(plant(SeedCatalog.CATEGORIES, now), now)

    fun state(
        categories: List<SeedCategory>,
        now: Long,
    ): DemoState = plant(categories, now).state

    fun plant(
        categories: List<SeedCategory>,
        now: Long,
    ): Planted {
        var state = DemoState()
        val productIds = mutableMapOf<String, String>()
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
                products.getOrNull(round)?.let { item ->
                    val shelved = state.shelve(categoryId, item, now)
                    state = shelved.state
                    productIds[item.slug] = shelved.value
                }
            }
        }
        return Planted(state, productIds)
    }

    private fun DemoState.shelve(
        categoryId: String,
        item: SeedProduct,
        now: Long,
    ): Change<String> {
        val created = createProduct(categoryId, item.name, item.description, item.price, item.imageUrl, now)
        val productId = created.value.productId
        if (!item.published) return Change(created.state, productId)
        val published = created.state.publishProduct(productId, now).state
        if (item.stock <= 0) return Change(published, productId)
        return Change(published.receiveStock(RECEIPT_KEY_PREFIX + item.slug, productId, item.stock).state, productId)
    }
}
