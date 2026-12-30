package com.gijun.commerce.client.core.api

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.core.model.AccessToken
import com.gijun.commerce.client.core.model.AdminProductQuery
import com.gijun.commerce.client.core.model.AdminShipmentQuery
import com.gijun.commerce.client.core.model.Cart
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.ImageFile
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.model.OrderPage
import com.gijun.commerce.client.core.model.OrderQuery
import com.gijun.commerce.client.core.model.Payment
import com.gijun.commerce.client.core.model.PlacedOrder
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.model.ProductPage
import com.gijun.commerce.client.core.model.ProductQuery
import com.gijun.commerce.client.core.model.Shipment
import com.gijun.commerce.client.core.model.ShipmentPage
import com.gijun.commerce.client.core.model.ShippingAddress
import com.gijun.commerce.client.core.model.Stock
import com.gijun.commerce.client.core.model.UploadedImage
import com.gijun.commerce.client.core.model.User

class ApiException(
    val code: String,
    override val message: String,
) : RuntimeException(message) {
    constructor(code: ApiErrorCode, message: String = "") : this(code.name, message)

    val errorCode: ApiErrorCode? get() = ApiErrorCode.of(code)

    val httpStatus: Int? get() = code.takeIf { it.startsWith(STATUS_PREFIX) }?.removePrefix(STATUS_PREFIX)?.toIntOrNull()

    companion object {
        const val UNAUTHORIZED = 401
        const val FORBIDDEN = 403
        const val NOT_FOUND = 404
        const val UNPROCESSABLE = 422
        private const val STATUS_PREFIX = "HTTP_"

        fun ofStatus(
            status: Int,
            message: String = "",
        ): ApiException = ApiException(STATUS_PREFIX + status, message)
    }
}

interface CommerceApi {
    suspend fun signup(
        email: String,
        password: String,
    ): String

    suspend fun login(
        email: String,
        password: String,
    ): AccessToken

    suspend fun me(): User

    suspend fun categories(): List<Category>

    suspend fun products(query: ProductQuery = ProductQuery()): ProductPage

    suspend fun product(productId: String): Product

    suspend fun cart(): Cart

    suspend fun setCartLine(
        productId: String,
        quantity: Long,
    ): Cart

    suspend fun removeCartLine(productId: String)

    suspend fun placeOrder(
        idempotencyKey: String,
        shippingAddress: ShippingAddress,
    ): PlacedOrder

    suspend fun orders(query: OrderQuery = OrderQuery()): OrderPage

    suspend fun order(orderId: String): Order

    suspend fun cancelOrder(orderId: String): Order

    suspend fun pay(
        idempotencyKey: String,
        orderId: String,
        cardNumber: String,
    ): Payment

    suspend fun payments(orderId: String): List<Payment>

    suspend fun shipments(orderId: String): List<Shipment>

    suspend fun adminCategories(): List<Category>

    suspend fun createCategory(
        name: String,
        parentId: String? = null,
    ): Category

    suspend fun renameCategory(
        categoryId: String,
        name: String,
    ): Category

    suspend fun deactivateCategory(categoryId: String): Category

    suspend fun uploadProductImage(file: ImageFile): UploadedImage

    suspend fun createProduct(
        categoryId: String,
        name: String,
        description: String,
        price: Long,
        imageUrl: String? = null,
    ): Product

    suspend fun publishProduct(productId: String): Product

    suspend fun adminProducts(query: AdminProductQuery = AdminProductQuery()): ProductPage

    suspend fun receiveStock(
        idempotencyKey: String,
        productId: String,
        quantity: Long,
    ): Stock

    suspend fun stock(productId: String): Stock

    suspend fun shipShipment(
        shipmentId: String,
        trackingNo: String,
    ): Shipment

    suspend fun deliverShipment(shipmentId: String): Shipment

    suspend fun adminShipments(query: AdminShipmentQuery = AdminShipmentQuery()): ShipmentPage
}
