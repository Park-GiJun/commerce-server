package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.CategoryStatus
import com.gijun.commerce.client.contract.UserRole
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.api.CommerceApi
import com.gijun.commerce.client.core.model.AdminProductQuery
import com.gijun.commerce.client.core.model.AdminShipmentQuery
import com.gijun.commerce.client.core.model.Cart
import com.gijun.commerce.client.core.model.CartLine
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.model.OrderLine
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
import com.gijun.commerce.client.core.model.Shortage
import com.gijun.commerce.client.core.model.Stock
import com.gijun.commerce.client.core.platform.EpochClock
import com.gijun.commerce.client.core.platform.KeyValueStore

class DemoCommerceApi internal constructor(
    storage: KeyValueStore,
    private val clock: EpochClock,
    private val reservationDelayMillis: Long,
    private val seed: (Long) -> DemoState,
    private val currentUser: () -> String?,
) : CommerceApi {
    constructor(
        storage: KeyValueStore,
        clock: EpochClock,
        reservationDelayMillis: Long = DEFAULT_RESERVATION_DELAY_MILLIS,
        currentUser: () -> String?,
    ) : this(storage, clock, reservationDelayMillis, DemoSeed::state, currentUser)

    private val store = DemoStore(storage)
    private var state: DemoState = store.load() ?: seed(clock.nowMillis()).also { store.save(it) }

    fun reset() {
        keep(seed(clock.nowMillis()))
    }

    override suspend fun categories(): List<Category> = read { it.categoryTree(includeInactive = false) }

    override suspend fun products(query: ProductQuery): ProductPage =
        read { current ->
            val page = current.productPage(query)
            ProductPage(page.items.map { it.toModel() }, page.nextCursor)
        }

    override suspend fun product(productId: String): Product = read { it.publishedProduct(productId).toModel() }

    override suspend fun cart(): Cart {
        val userId = user()
        return read { it.cartModel(userId) }
    }

    override suspend fun setCartLine(
        productId: String,
        quantity: Long,
    ): Cart {
        val userId = user()
        return write { current, now ->
            val next = current.setCartLine(userId, productId, quantity, now)
            Change(next, next.cartModel(userId))
        }
    }

    override suspend fun removeCartLine(productId: String) {
        val userId = user()
        write { current, _ -> Change(current.removeCartLine(userId, productId), Unit) }
    }

    override suspend fun placeOrder(
        idempotencyKey: String,
        shippingAddress: ShippingAddress,
    ): PlacedOrder {
        val userId = user()
        return write { current, now ->
            val change = current.placeOrder(userId, idempotencyKey, shippingAddress, now)
            Change(change.state, PlacedOrder(change.value.orderId, change.value.status))
        }
    }

    override suspend fun orders(query: OrderQuery): OrderPage {
        val userId = user()
        return read { current ->
            val page = current.orderPage(userId, query)
            OrderPage(page.items.map { it.toModel() }, page.nextCursor)
        }
    }

    override suspend fun order(orderId: String): Order {
        val userId = user()
        return read { it.findOrder(userId, orderId).toModel(withShortages = true) }
    }

    override suspend fun cancelOrder(orderId: String): Order {
        val userId = user()
        return write { current, _ -> current.cancelOrder(userId, orderId).mapValue { it.toModel() } }
    }

    override suspend fun pay(
        idempotencyKey: String,
        orderId: String,
        cardNumber: String,
    ): Payment {
        val userId = user()
        return write { current, now ->
            current.pay(userId, idempotencyKey, orderId, cardNumber, now).mapValue { it.toModel() }
        }
    }

    override suspend fun payments(orderId: String): List<Payment> {
        val userId = user()
        return read { current -> current.paymentsOf(userId, orderId).map { it.toModel() } }
    }

    override suspend fun shipments(orderId: String): List<Shipment> {
        val userId = user()
        return read { current -> current.shipmentsOf(userId, orderId).map { it.toModel() } }
    }

    override suspend fun adminCategories(): List<Category> {
        admin()
        return read { it.categoryTree(includeInactive = true) }
    }

    override suspend fun createCategory(
        name: String,
        parentId: String?,
    ): Category {
        admin()
        return write { current, now -> current.createCategory(name, parentId, now).mapValue { it.toModel() } }
    }

    override suspend fun renameCategory(
        categoryId: String,
        name: String,
    ): Category {
        admin()
        return write { current, _ -> current.renameCategory(categoryId, name).mapValue { it.toModel() } }
    }

    override suspend fun deactivateCategory(categoryId: String): Category {
        admin()
        return write { current, now -> current.deactivateCategory(categoryId, now).mapValue { it.toModel() } }
    }

    override suspend fun createProduct(
        categoryId: String,
        name: String,
        description: String,
        price: Long,
        imageUrl: String?,
    ): Product {
        admin()
        return write { current, now ->
            current.createProduct(categoryId, name, description, price, imageUrl, now).mapValue { it.toModel() }
        }
    }

    override suspend fun publishProduct(productId: String): Product {
        admin()
        return write { current, now -> current.publishProduct(productId, now).mapValue { it.toModel() } }
    }

    override suspend fun adminProducts(query: AdminProductQuery): ProductPage {
        admin()
        return read { current ->
            val page = current.adminProductPage(query)
            ProductPage(page.items.map { it.toModel() }, page.nextCursor)
        }
    }

    override suspend fun receiveStock(
        idempotencyKey: String,
        productId: String,
        quantity: Long,
    ): Stock {
        admin()
        return write { current, _ -> current.receiveStock(idempotencyKey, productId, quantity).mapValue { it.toModel() } }
    }

    override suspend fun stock(productId: String): Stock {
        admin()
        return read { it.findStock(productId).toModel() }
    }

    override suspend fun shipShipment(
        shipmentId: String,
        trackingNo: String,
    ): Shipment {
        admin()
        return write { current, now -> current.shipShipment(shipmentId, trackingNo, now).mapValue { it.toModel() } }
    }

    override suspend fun deliverShipment(shipmentId: String): Shipment {
        admin()
        return write { current, now -> current.deliverShipment(shipmentId, now).mapValue { it.toModel() } }
    }

    override suspend fun adminShipments(query: AdminShipmentQuery): ShipmentPage {
        admin()
        return read { current ->
            val page = current.adminShipmentPage(query)
            ShipmentPage(page.items.map { it.toModel() }, page.nextCursor)
        }
    }

    private fun user(): String =
        currentUser()?.trim()?.takeIf { it.isNotEmpty() } ?: throw ApiException.ofStatus(ApiException.UNAUTHORIZED)

    private fun admin() {
        if (DemoAccounts.roleOf(user()) != UserRole.ADMIN) throw ApiException.ofStatus(ApiException.FORBIDDEN)
    }

    private fun <T> read(block: (DemoState) -> T): T = block(settled())

    private fun <T> write(block: (DemoState, Long) -> Change<T>): T {
        val now = clock.nowMillis()
        val change = block(settled(now), now)
        keep(change.state)
        return change.value
    }

    private fun settled(now: Long = clock.nowMillis()): DemoState {
        keep(state.settle(now, reservationDelayMillis))
        return state
    }

    private fun keep(next: DemoState) {
        if (next == state) return
        state = next
        store.save(next)
    }

    companion object {
        const val DEFAULT_RESERVATION_DELAY_MILLIS = 1_500L
    }
}

private fun <T, R> Change<T>.mapValue(transform: (T) -> R): Change<R> = Change(state, transform(value))

private fun DemoState.categoryTree(includeInactive: Boolean): List<Category> {
    val visible = categories.filter { includeInactive || it.status == CategoryStatus.ACTIVE }
    val byParent = visible.groupBy { it.parentId }

    fun build(record: CategoryRecord): Category =
        record.toModel(byParent[record.categoryId].orEmpty().sortedBy { it.categoryId }.map { build(it) })

    return byParent[null].orEmpty().sortedBy { it.categoryId }.map { build(it) }
}

private fun DemoState.cartModel(userId: String): Cart =
    Cart(
        cartOf(userId).mapNotNull { line ->
            products
                .firstOrNull { it.productId == line.productId }
                ?.let { CartLine(line.productId, it.name, it.price, line.quantity, it.imageUrl) }
        },
    )

private fun CategoryRecord.toModel(children: List<Category> = emptyList()): Category =
    Category(categoryId, name, depth, children, parentId, status)

private fun ProductRecord.toModel(): Product = Product(productId, categoryId, name, description, price, status, imageUrl)

private fun StockRecord.toModel(): Stock = Stock(productId, availableQuantity, reservedQuantity)

private fun OrderRecord.toModel(withShortages: Boolean = false): Order =
    Order(
        orderId = orderId,
        status = status,
        itemsAmount = itemsAmount,
        shippingFee = shippingFee,
        totalAmount = totalAmount,
        placedAtMillis = placedAt,
        lines = lines.map { OrderLine(it.lineNo, it.productId, it.productName, it.unitPrice, it.quantity, it.lineAmount, it.imageUrl) },
        shippingAddress = ShippingAddress(recipientName, recipientPhone, address),
        paymentDeadlineMillis = paymentDeadline,
        rejectReason = rejectReason,
        cancelReason = cancelReason,
        shortages = if (withShortages) shortages.map { Shortage(it.productId, it.requested, it.available) } else emptyList(),
    )

private fun PaymentRecord.toModel(): Payment =
    Payment(paymentId, orderId, amount, status, cardLast4, requestedAt, declineReason)

private fun ShipmentRecord.toModel(): Shipment =
    Shipment(
        shipmentId = shipmentId,
        orderId = orderId,
        status = status,
        shippingAddress = ShippingAddress(recipientName, recipientPhone, address),
        createdAtMillis = createdAt,
        trackingNo = trackingNo,
        shippedAtMillis = shippedAt,
        deliveredAtMillis = deliveredAt,
    )
