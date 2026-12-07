package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.BucketGranularity
import com.gijun.commerce.client.contract.DisplayRules
import com.gijun.commerce.client.core.model.ExactMath
import com.gijun.commerce.client.core.rule.BucketSale
import com.gijun.commerce.client.core.rule.Purchase
import com.gijun.commerce.client.core.rule.Recommendation
import com.gijun.commerce.client.core.rule.SalesRanking
import com.gijun.commerce.client.core.rule.SalesWindow
import kotlinx.serialization.Serializable

@Serializable
internal data class SalesBucketRecord(
    val granularity: BucketGranularity,
    val productId: String,
    val bucketStart: Long,
    val quantity: Long,
)

@Serializable
internal data class PurchaseRecord(
    val userId: String,
    val productId: String,
    val quantity: Long,
    val firstPaidAt: Long,
    val lastPaidAt: Long,
)

internal data class RecommendedProducts(
    val fromPurchasedCategory: Boolean,
    val items: List<ProductRecord>,
)

internal fun DemoState.addSale(
    productId: String,
    quantity: Long,
    paidAt: Long,
): DemoState {
    if (quantity <= 0) return this
    var buckets = salesBuckets
    SalesWindow.bucketsOf(paidAt).forEach { slot ->
        val index =
            buckets.indexOfFirst {
                it.granularity == slot.granularity && it.productId == productId && it.bucketStart == slot.bucketStartMillis
            }
        buckets =
            if (index < 0) {
                buckets + SalesBucketRecord(slot.granularity, productId, slot.bucketStartMillis, quantity)
            } else {
                buckets.mapIndexed { at, row -> if (at == index) row.copy(quantity = ExactMath.add(row.quantity, quantity)) else row }
            }
    }
    return copy(salesBuckets = buckets)
}

internal fun DemoState.recordPaidOrder(
    order: OrderRecord,
    paidAt: Long,
): DemoState =
    order.lines.sortedBy { it.productId }.fold(this) { current, line ->
        current.addSale(line.productId, line.quantity, paidAt).addPurchase(order.userId, line.productId, line.quantity, paidAt)
    }

private fun DemoState.addPurchase(
    userId: String,
    productId: String,
    quantity: Long,
    paidAt: Long,
): DemoState {
    val earlier = purchases.firstOrNull { it.userId == userId && it.productId == productId }
    if (earlier == null) return copy(purchases = purchases + PurchaseRecord(userId, productId, quantity, paidAt, paidAt))
    val merged =
        earlier.copy(
            quantity = ExactMath.add(earlier.quantity, quantity),
            firstPaidAt = minOf(earlier.firstPaidAt, paidAt),
            lastPaidAt = maxOf(earlier.lastPaidAt, paidAt),
        )
    return copy(purchases = purchases.map { if (it.userId == userId && it.productId == productId) merged else it })
}

internal fun DemoState.sweepBuckets(now: Long): DemoState {
    val kept = salesBuckets.filter { it.bucketStart >= SalesWindow.sweepCutoff(it.granularity, now) }
    return if (kept.size == salesBuckets.size) this else copy(salesBuckets = kept)
}

internal fun DemoState.ranking(
    granularity: BucketGranularity,
    now: Long,
    size: Int,
    categoryIds: Set<String>? = null,
): List<ProductRecord> {
    if (!DisplayRules.isRankingSize(size)) fail(ApiErrorCode.INVALID_REQUEST)
    val sales = salesBuckets.filter { it.granularity == granularity }.map { BucketSale(it.productId, it.bucketStart, it.quantity) }
    return SalesRanking
        .rank(sales, SalesWindow.windowOf(granularity, now))
        .mapNotNull { displayableProduct(it) }
        .filter { categoryIds == null || it.categoryId in categoryIds }
        .take(size)
}

internal fun DemoState.recommendations(
    userId: String,
    now: Long,
    size: Int,
): RecommendedProducts {
    if (!DisplayRules.isRankingSize(size)) fail(ApiErrorCode.INVALID_REQUEST)
    val bought =
        purchases
            .filter { it.userId == userId }
            .map { Purchase(it.productId, displayableProduct(it.productId)?.categoryId, it.lastPaidAt) }
    val categories = Recommendation.memberCategories(bought).toSet()
    val categoryRanking = allRanked(now).filter { it.categoryId in categories }
    val picked = Recommendation.recommend(bought, categoryRanking.map { it.productId }, allRanked(now).map { it.productId }, size)
    return RecommendedProducts(picked.fromPurchasedCategory, picked.productIds.mapNotNull { displayableProduct(it) })
}

private fun DemoState.allRanked(now: Long): List<ProductRecord> {
    val sales = salesBuckets.filter { it.granularity == BucketGranularity.HOUR }.map { BucketSale(it.productId, it.bucketStart, it.quantity) }
    return SalesRanking.rank(sales, SalesWindow.windowOf(BucketGranularity.HOUR, now)).mapNotNull { displayableProduct(it) }
}
