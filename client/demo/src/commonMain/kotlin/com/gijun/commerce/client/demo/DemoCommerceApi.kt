package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.api.CommerceApi
import com.gijun.commerce.client.core.model.Cart
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.model.Product

class DemoCommerceApi : CommerceApi {
    override suspend fun categories(): List<Category> = emptyList()

    override suspend fun products(categoryId: String?): List<Product> = emptyList()

    override suspend fun product(productId: String): Product = throw ApiException(ApiErrorCode.PRODUCT_NOT_FOUND)

    override suspend fun cart(): Cart = Cart()

    override suspend fun orders(): List<Order> = emptyList()
}
