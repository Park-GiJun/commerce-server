package com.gijun.commerce.client.core.model

import com.gijun.commerce.client.contract.CancelReason
import com.gijun.commerce.client.contract.CategoryStatus
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.contract.PaymentDeclineReason
import com.gijun.commerce.client.contract.PaymentStatus
import com.gijun.commerce.client.contract.ProductSort
import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.contract.ReservationRejectReason
import com.gijun.commerce.client.contract.ShipmentStatus
import com.gijun.commerce.client.contract.UserRole

data class User(
    val userId: String,
    val email: String,
    val role: UserRole,
)

data class AccessToken(
    val accessToken: String,
    val expiresAtMillis: Long,
)

data class Category(
    val categoryId: String,
    val name: String,
    val depth: Int,
    val children: List<Category> = emptyList(),
    val parentId: String? = null,
    val status: CategoryStatus = CategoryStatus.ACTIVE,
)

data class Product(
    val productId: String,
    val categoryId: String,
    val name: String,
    val description: String,
    val price: Long,
    val status: ProductStatus = ProductStatus.PUBLISHED,
    val imageUrl: String? = null,
)

data class ProductQuery(
    val categoryId: String? = null,
    val q: String? = null,
    val sort: ProductSort = ProductSort.DEFAULT,
    val size: Int = CommerceRules.PAGE_SIZE_DEFAULT,
    val cursor: String? = null,
)

data class ProductPage(
    val items: List<Product>,
    val nextCursor: String? = null,
)

data class Stock(
    val productId: String,
    val availableQuantity: Long,
    val reservedQuantity: Long,
)

data class CartLine(
    val productId: String,
    val name: String,
    val unitPrice: Long,
    val quantity: Long,
    val imageUrl: String? = null,
) {
    val lineAmount: Long get() = ExactMath.multiply(unitPrice, quantity)
}

data class Cart(
    val lines: List<CartLine> = emptyList(),
) {
    val itemsAmount: Long get() = lines.fold(0L) { sum, line -> ExactMath.add(sum, line.lineAmount) }
}

data class ShippingAddress(
    val recipientName: String,
    val recipientPhone: String,
    val address: String,
)

data class OrderLine(
    val lineNo: Int,
    val productId: String,
    val productName: String,
    val unitPrice: Long,
    val quantity: Long,
    val lineAmount: Long,
    val imageUrl: String? = null,
)

data class Shortage(
    val productId: String,
    val requested: Long,
    val available: Long,
)

data class PlacedOrder(
    val orderId: String,
    val status: OrderStatus,
)

data class Order(
    val orderId: String,
    val status: OrderStatus,
    val itemsAmount: Long,
    val shippingFee: Long,
    val totalAmount: Long,
    val placedAtMillis: Long,
    val lines: List<OrderLine>,
    val shippingAddress: ShippingAddress,
    val paymentDeadlineMillis: Long? = null,
    val rejectReason: ReservationRejectReason? = null,
    val cancelReason: CancelReason? = null,
    val shortages: List<Shortage> = emptyList(),
)

data class OrderQuery(
    val status: OrderStatus? = null,
    val cursor: String? = null,
    val size: Int = CommerceRules.PAGE_SIZE_DEFAULT,
)

data class AdminProductQuery(
    val status: ProductStatus? = null,
    val cursor: String? = null,
    val size: Int = CommerceRules.PAGE_SIZE_DEFAULT,
)

data class AdminShipmentQuery(
    val status: ShipmentStatus? = null,
    val cursor: String? = null,
    val size: Int = CommerceRules.PAGE_SIZE_DEFAULT,
)

data class OrderPage(
    val items: List<Order>,
    val nextCursor: String? = null,
)

data class Payment(
    val paymentId: String,
    val orderId: String,
    val amount: Long,
    val status: PaymentStatus,
    val cardLast4: String,
    val requestedAtMillis: Long,
    val declineReason: PaymentDeclineReason? = null,
)

data class Shipment(
    val shipmentId: String,
    val orderId: String,
    val status: ShipmentStatus,
    val shippingAddress: ShippingAddress,
    val createdAtMillis: Long,
    val trackingNo: String? = null,
    val shippedAtMillis: Long? = null,
    val deliveredAtMillis: Long? = null,
)

data class ShipmentPage(
    val items: List<Shipment>,
    val nextCursor: String? = null,
)
