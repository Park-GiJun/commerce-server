package com.gijun.commerce.client.core.gateway

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.ApiHeaders
import com.gijun.commerce.client.contract.ApiPaths
import com.gijun.commerce.client.contract.ApiQuery
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.api.CommerceApi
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
import com.gijun.commerce.client.core.text.GatewayText
import kotlin.coroutines.cancellation.CancellationException

class GatewayCommerceApi(
    private val transport: HttpTransport,
) : CommerceApi {
    override suspend fun categories(): List<Category> = list(read(ApiPaths.CATEGORIES)).map(::category)

    override suspend fun products(query: ProductQuery): ProductPage {
        val data = obj(read(ApiPaths.PRODUCTS, productQuery(query)))
        return ProductPage(list(data["items"]).map(::product), data["nextCursor"] as String?)
    }

    override suspend fun product(productId: String): Product = product(read(ApiPaths.product(productId)))

    override suspend fun cart(): Cart = notConnected()

    override suspend fun setCartLine(
        productId: String,
        quantity: Long,
    ): Cart = notConnected()

    override suspend fun removeCartLine(productId: String): Unit = notConnected()

    override suspend fun placeOrder(
        idempotencyKey: String,
        shippingAddress: ShippingAddress,
    ): PlacedOrder = notConnected()

    override suspend fun orders(query: OrderQuery): OrderPage = notConnected()

    override suspend fun order(orderId: String): Order = notConnected()

    override suspend fun cancelOrder(orderId: String): Order = notConnected()

    override suspend fun pay(
        idempotencyKey: String,
        orderId: String,
        cardNumber: String,
    ): Payment = notConnected()

    override suspend fun payments(orderId: String): List<Payment> = notConnected()

    override suspend fun shipments(orderId: String): List<Shipment> = notConnected()

    override suspend fun uploadProductImage(file: ImageFile): UploadedImage = notConnected()

    override suspend fun adminCategories(): List<Category> = notConnected()

    override suspend fun createCategory(
        name: String,
        parentId: String?,
    ): Category = notConnected()

    override suspend fun renameCategory(
        categoryId: String,
        name: String,
    ): Category = notConnected()

    override suspend fun deactivateCategory(categoryId: String): Category = notConnected()

    override suspend fun createProduct(
        categoryId: String,
        name: String,
        description: String,
        price: Long,
        imageUrl: String?,
    ): Product = notConnected()

    override suspend fun publishProduct(productId: String): Product = notConnected()

    override suspend fun adminProducts(query: AdminProductQuery): ProductPage = notConnected()

    override suspend fun receiveStock(
        idempotencyKey: String,
        productId: String,
        quantity: Long,
    ): Stock = notConnected()

    override suspend fun stock(productId: String): Stock = notConnected()

    override suspend fun shipShipment(
        shipmentId: String,
        trackingNo: String,
    ): Shipment = notConnected()

    override suspend fun deliverShipment(shipmentId: String): Shipment = notConnected()

    override suspend fun adminShipments(query: AdminShipmentQuery): ShipmentPage = notConnected()

    private suspend fun read(
        path: String,
        query: List<Pair<String, String>> = emptyList(),
    ): Any? {
        val reply =
            try {
                transport.get(path, query, HEADERS)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                throw ApiException(UNREACHABLE, GatewayText.UNREACHABLE)
            }
        val envelope =
            try {
                JsonReader.parse(reply.body) as? Map<*, *>
            } catch (_: JsonFormatException) {
                null
            }
        if (reply.status !in SUCCESS) throw failure(reply.status, envelope)
        return envelope?.get("data") ?: throw ApiException(BROKEN_REPLY, GatewayText.BROKEN_REPLY)
    }

    private fun failure(
        status: Int,
        envelope: Map<*, *>?,
    ): ApiException {
        val code = (envelope?.get("error") as? Map<*, *>)?.get("code") as? String
        return if (code != null && ApiErrorCode.of(code) != null) ApiException(code, "") else ApiException.ofStatus(status)
    }

    private fun category(node: Any?): Category {
        val fields = obj(node)
        return Category(
            categoryId = text(fields, "categoryId"),
            name = text(fields, "name"),
            depth = long(fields, "depth").toInt(),
            children = list(fields["children"]).map(::category),
            parentId = fields["parentId"] as String?,
        )
    }

    private fun product(node: Any?): Product {
        val fields = obj(node)
        return Product(
            productId = text(fields, "productId"),
            categoryId = text(fields, "categoryId"),
            name = text(fields, "name"),
            description = fields["description"] as? String ?: "",
            price = long(fields, "price"),
            imageUrl = fields["imageUrl"] as String?,
        )
    }

    private fun obj(node: Any?): Map<*, *> = node as? Map<*, *> ?: throw ApiException(BROKEN_REPLY, GatewayText.BROKEN_REPLY)

    private fun list(node: Any?): List<*> = node as? List<*> ?: throw ApiException(BROKEN_REPLY, GatewayText.BROKEN_REPLY)

    private fun text(
        fields: Map<*, *>,
        key: String,
    ): String = fields[key] as? String ?: throw ApiException(BROKEN_REPLY, GatewayText.BROKEN_REPLY)

    private fun long(
        fields: Map<*, *>,
        key: String,
    ): Long = fields[key] as? Long ?: throw ApiException(BROKEN_REPLY, GatewayText.BROKEN_REPLY)

    private fun notConnected(): Nothing = throw ApiException(NOT_CONNECTED, GatewayText.NOT_CONNECTED)

    companion object {
        const val NOT_CONNECTED = "GATEWAY_NOT_CONNECTED"
        const val UNREACHABLE = "GATEWAY_UNREACHABLE"
        const val BROKEN_REPLY = "GATEWAY_BROKEN_REPLY"
        private val SUCCESS = 200..299
        private val HEADERS = mapOf(ApiHeaders.API_VERSION to ApiHeaders.API_VERSION_DEFAULT, "Accept" to "application/json")

        fun productQuery(query: ProductQuery): List<Pair<String, String>> =
            listOfNotNull(
                query.categoryId?.let { ApiQuery.CATEGORY_ID to it },
                query.q?.trim()?.takeIf { it.isNotEmpty() }?.let { ApiQuery.Q to it },
                ApiQuery.SORT to query.sort.name,
                ApiQuery.SIZE to query.size.toString(),
                query.cursor?.let { ApiQuery.CURSOR to it },
            )
    }
}
