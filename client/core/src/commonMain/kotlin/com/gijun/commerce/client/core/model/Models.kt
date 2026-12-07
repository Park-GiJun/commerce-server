package com.gijun.commerce.client.core.model

import com.gijun.commerce.client.contract.OrderStatus

data class Category(
    val categoryId: String,
    val name: String,
    val depth: Int,
    val children: List<Category> = emptyList(),
)

data class Product(
    val productId: String,
    val categoryId: String,
    val name: String,
    val description: String,
    val price: Long,
)

data class CartLine(
    val productId: String,
    val name: String,
    val unitPrice: Long,
    val quantity: Long,
) {
    val lineAmount: Long get() = ExactMath.multiply(unitPrice, quantity)
}

data class Cart(
    val lines: List<CartLine> = emptyList(),
) {
    val itemsAmount: Long get() = lines.fold(0L) { sum, line -> ExactMath.add(sum, line.lineAmount) }
}

data class Order(
    val orderId: String,
    val status: OrderStatus,
    val itemsAmount: Long,
    val shippingFee: Long,
    val totalAmount: Long,
    val placedAtMillis: Long,
)
