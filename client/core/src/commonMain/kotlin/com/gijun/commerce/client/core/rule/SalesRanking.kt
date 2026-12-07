package com.gijun.commerce.client.core.rule

import com.gijun.commerce.client.contract.BucketGranularity
import com.gijun.commerce.client.contract.DisplayRules

data class BucketSlot(
    val granularity: BucketGranularity,
    val bucketStartMillis: Long,
)

data class BucketSale(
    val productId: String,
    val bucketStartMillis: Long,
    val quantity: Long,
)

object SalesWindow {
    const val MILLIS_PER_MINUTE = 60_000L
    const val MILLIS_PER_HOUR = 60 * MILLIS_PER_MINUTE
    const val MILLIS_PER_DAY = 24 * MILLIS_PER_HOUR

    fun unitMillis(granularity: BucketGranularity): Long =
        when (granularity) {
            BucketGranularity.MINUTE -> MILLIS_PER_MINUTE
            BucketGranularity.HOUR -> MILLIS_PER_HOUR
        }

    fun bucketStart(
        granularity: BucketGranularity,
        atMillis: Long,
    ): Long = atMillis - atMillis.mod(unitMillis(granularity))

    fun bucketsOf(paidAtMillis: Long): List<BucketSlot> = BucketGranularity.entries.map { BucketSlot(it, bucketStart(it, paidAtMillis)) }

    fun bucketCount(granularity: BucketGranularity): Int =
        when (granularity) {
            BucketGranularity.MINUTE -> DisplayRules.REALTIME_WINDOW_MINUTES
            BucketGranularity.HOUR -> DisplayRules.POPULAR_WINDOW_HOURS
        }

    fun windowOf(
        granularity: BucketGranularity,
        nowMillis: Long,
    ): LongRange {
        val last = bucketStart(granularity, nowMillis)
        return (last - (bucketCount(granularity) - 1) * unitMillis(granularity))..last
    }

    fun sweepCutoff(
        granularity: BucketGranularity,
        nowMillis: Long,
    ): Long =
        bucketStart(granularity, nowMillis) -
            when (granularity) {
                BucketGranularity.MINUTE -> DisplayRules.MINUTE_BUCKET_RETENTION_HOURS * MILLIS_PER_HOUR
                BucketGranularity.HOUR -> DisplayRules.HOUR_BUCKET_RETENTION_DAYS * MILLIS_PER_DAY
            }
}

object SalesRanking {
    private class Total(
        val productId: String,
        val quantity: Long,
        val latestBucket: Long,
    )

    fun rank(
        sales: List<BucketSale>,
        window: LongRange,
    ): List<String> =
        sales
            .filter { it.bucketStartMillis in window && it.quantity > 0 }
            .groupBy { it.productId }
            .map { (productId, rows) -> Total(productId, rows.sumOf { it.quantity }, rows.maxOf { it.bucketStartMillis }) }
            .sortedWith(compareByDescending<Total> { it.quantity }.thenByDescending { it.latestBucket }.thenBy { it.productId })
            .map { it.productId }
}

data class Purchase(
    val productId: String,
    val categoryId: String?,
    val lastPaidAtMillis: Long,
)

data class Recommended(
    val fromPurchasedCategory: Boolean,
    val productIds: List<String>,
)

object Recommendation {
    fun memberCategories(purchases: List<Purchase>): List<String> =
        purchases
            .sortedWith(compareByDescending<Purchase> { it.lastPaidAtMillis }.thenBy { it.productId })
            .mapNotNull { it.categoryId }
            .distinct()
            .take(DisplayRules.RECOMMENDATION_CATEGORY_LIMIT)

    fun recommend(
        purchases: List<Purchase>,
        categoryRanking: List<String>,
        overallRanking: List<String>,
        size: Int,
    ): Recommended {
        val bought = purchases.map { it.productId }.toSet()
        val fallback = overallRanking.filter { it !in bought }
        if (memberCategories(purchases).isEmpty()) return Recommended(false, fallback.take(size))
        val picked = categoryRanking.filter { it !in bought }.distinct()
        return Recommended(true, (picked + fallback.filter { it !in picked }).take(size))
    }
}
