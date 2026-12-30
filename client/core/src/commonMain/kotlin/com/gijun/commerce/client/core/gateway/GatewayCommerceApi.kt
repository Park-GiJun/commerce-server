package com.gijun.commerce.client.core.gateway

import com.gijun.commerce.client.contract.ApiPaths
import com.gijun.commerce.client.contract.ApiQuery
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.api.CommerceApi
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
import com.gijun.commerce.client.core.text.GatewayText

class GatewayCommerceApi(
    transport: HttpTransport,
) : CommerceApi {
    private val reader = GatewayReader(transport)

    override suspend fun signup(
        email: String,
        password: String,
    ): String = notConnected()

    override suspend fun login(
        email: String,
        password: String,
    ): AccessToken = notConnected()

    override suspend fun me(): User = notConnected()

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

    private suspend fun read(
        path: String,
        query: List<Pair<String, String>> = emptyList(),
    ): Any? = reader.read(path, query)

    private fun obj(node: Any?): Map<*, *> = reader.obj(node)

    private fun list(node: Any?): List<*> = reader.list(node)

    private fun text(
        fields: Map<*, *>,
        key: String,
    ): String = reader.text(fields, key)

    private fun long(
        fields: Map<*, *>,
        key: String,
    ): Long = reader.long(fields, key)

    private fun notConnected(): Nothing = throw ApiException(NOT_CONNECTED, GatewayText.NOT_CONNECTED)

    companion object {
        const val NOT_CONNECTED = "GATEWAY_NOT_CONNECTED"
        const val UNREACHABLE = "GATEWAY_UNREACHABLE"
        const val BROKEN_REPLY = "GATEWAY_BROKEN_REPLY"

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
