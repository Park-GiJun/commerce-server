package com.gijun.commerce.client.core.api

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.core.model.Cart
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.model.Product

class ApiException(
    val code: String,
    override val message: String,
) : RuntimeException(message) {
    constructor(code: ApiErrorCode, message: String = "") : this(code.name, message)

    val errorCode: ApiErrorCode? get() = ApiErrorCode.of(code)
}

interface CommerceApi {
    suspend fun categories(): List<Category>

    suspend fun products(categoryId: String? = null): List<Product>

    suspend fun product(productId: String): Product

    suspend fun cart(): Cart

    suspend fun orders(): List<Order>
}
