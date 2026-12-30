package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CancelReason
import com.gijun.commerce.client.contract.CategoryStatus
import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.contract.PaymentDeclineReason
import com.gijun.commerce.client.contract.PaymentStatus
import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.contract.ReservationRejectReason
import com.gijun.commerce.client.contract.ShipmentStatus
import com.gijun.commerce.client.core.api.ApiException
import kotlinx.serialization.Serializable

@Serializable
internal data class DemoState(
    val categorySeq: Long = 0,
    val productSeq: Long = 0,
    val uuidSeq: Long = 0,
    val categories: List<CategoryRecord> = emptyList(),
    val products: List<ProductRecord> = emptyList(),
    val stocks: List<StockRecord> = emptyList(),
    val receipts: List<ReceiptRecord> = emptyList(),
    val cartLines: List<CartLineRecord> = emptyList(),
    val orders: List<OrderRecord> = emptyList(),
    val payments: List<PaymentRecord> = emptyList(),
    val shipments: List<ShipmentRecord> = emptyList(),
    val promotions: List<PromotionRecord> = emptyList(),
    val exhibitions: List<ExhibitionRecord> = emptyList(),
    val salesBuckets: List<SalesBucketRecord> = emptyList(),
    val purchases: List<PurchaseRecord> = emptyList(),
    val signedUpEmails: List<String> = emptyList(),
) {
    companion object {
        const val VERSION = 10
    }
}

internal data class Change<T>(
    val state: DemoState,
    val value: T,
)

@Serializable
internal data class CategoryRecord(
    val categoryId: String,
    val parentId: String?,
    val depth: Int,
    val name: String,
    val status: CategoryStatus,
    val createdAt: Long,
    val deactivatedAt: Long? = null,
)

@Serializable
internal data class ProductRecord(
    val productId: String,
    val categoryId: String,
    val name: String,
    val description: String,
    val price: Long,
    val status: ProductStatus,
    val createdAt: Long,
    val publishedAt: Long? = null,
    val imageUrl: String? = null,
)

@Serializable
internal data class StockRecord(
    val productId: String,
    val availableQuantity: Long,
    val reservedQuantity: Long,
)

@Serializable
internal data class ReceiptRecord(
    val productId: String,
    val idempotencyKey: String,
    val quantity: Long,
)

@Serializable
internal data class CartLineRecord(
    val userId: String,
    val productId: String,
    val quantity: Long,
    val addedAt: Long,
    val updatedAt: Long,
)

@Serializable
internal data class OrderLineRecord(
    val lineNo: Int,
    val productId: String,
    val productName: String,
    val unitPrice: Long,
    val quantity: Long,
    val lineAmount: Long,
    val imageUrl: String? = null,
)

@Serializable
internal data class OrderRecord(
    val orderId: String,
    val userId: String,
    val status: OrderStatus,
    val itemsAmount: Long,
    val shippingFee: Long,
    val totalAmount: Long,
    val recipientName: String,
    val recipientPhone: String,
    val address: String,
    val idempotencyKey: String,
    val placedAt: Long,
    val lines: List<OrderLineRecord>,
    val paymentDeadline: Long? = null,
    val rejectReason: ReservationRejectReason? = null,
    val cancelReason: CancelReason? = null,
    val shortages: List<ShortageRecord> = emptyList(),
)

@Serializable
internal data class PaymentRecord(
    val paymentId: String,
    val orderId: String,
    val userId: String,
    val amount: Long,
    val status: PaymentStatus,
    val cardLast4: String,
    val idempotencyKey: String,
    val requestedAt: Long,
    val declineReason: PaymentDeclineReason? = null,
)

@Serializable
internal data class ShipmentRecord(
    val shipmentId: String,
    val orderId: String,
    val userId: String,
    val recipientName: String,
    val recipientPhone: String,
    val address: String,
    val status: ShipmentStatus,
    val createdAt: Long,
    val trackingNo: String? = null,
    val shippedAt: Long? = null,
    val deliveredAt: Long? = null,
)

internal object DemoIds {
    private const val SEQUENCE_DIGITS = 4
    private const val UUID_TAIL_DIGITS = 12
    private const val UUID_HEAD = "00000000-0000-4000-8000-"

    fun category(seq: Long): String = "C" + seq.toString().padStart(SEQUENCE_DIGITS, '0')

    fun product(seq: Long): String = "P" + seq.toString().padStart(SEQUENCE_DIGITS, '0')

    fun uuid(seq: Long): String = UUID_HEAD + seq.toString().padStart(UUID_TAIL_DIGITS, '0')
}

internal fun fail(code: ApiErrorCode): Nothing = throw ApiException(code)

internal fun DemoState.nextUuid(): Pair<DemoState, String> {
    val seq = uuidSeq + 1
    return copy(uuidSeq = seq) to DemoIds.uuid(seq)
}
