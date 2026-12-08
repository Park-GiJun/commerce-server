package com.gijun.commerce.client.core.gateway

import com.gijun.commerce.client.core.api.CommerceApi
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.model.ProductPage
import com.gijun.commerce.client.core.model.ProductQuery

class MixedCommerceApi(
    private val catalog: CommerceApi,
    rest: CommerceApi,
) : CommerceApi by rest {
    override suspend fun categories(): List<Category> = catalog.categories()

    override suspend fun products(query: ProductQuery): ProductPage = catalog.products(query)

    override suspend fun product(productId: String): Product = catalog.product(productId)
}
