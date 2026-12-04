package com.gijun.commerce.contracts

object CommerceTopics {
    const val DLT_SUFFIX = ".DLT"

    const val PRODUCT_PUBLISHED_V1 = "commerce.catalog.product.published.v1"
    const val ORDER_PLACED_V1 = "commerce.order.order.placed.v1"
    const val RESERVATION_RESERVED_V1 = "commerce.inventory.reservation.reserved.v1"
    const val RESERVATION_REJECTED_V1 = "commerce.inventory.reservation.rejected.v1"
    const val ORDER_CONFIRMED_V1 = "commerce.order.order.confirmed.v1"
    const val PAYMENT_APPROVED_V1 = "commerce.payment.payment.approved.v1"
    const val PAYMENT_DECLINED_V1 = "commerce.payment.payment.declined.v1"
    const val ORDER_PAID_V1 = "commerce.order.order.paid.v1"
    const val ORDER_CANCELLED_V1 = "commerce.order.order.cancelled.v1"
    const val SHIPMENT_SHIPPED_V1 = "commerce.shipping.shipment.shipped.v1"
    const val SHIPMENT_DELIVERED_V1 = "commerce.shipping.shipment.delivered.v1"

    val PARTITIONS: Map<String, Int> =
        mapOf(
            PRODUCT_PUBLISHED_V1 to 3,
            ORDER_PLACED_V1 to 6,
            RESERVATION_RESERVED_V1 to 6,
            RESERVATION_REJECTED_V1 to 6,
            ORDER_CONFIRMED_V1 to 6,
            PAYMENT_APPROVED_V1 to 6,
            PAYMENT_DECLINED_V1 to 6,
            ORDER_PAID_V1 to 6,
            ORDER_CANCELLED_V1 to 6,
            SHIPMENT_SHIPPED_V1 to 6,
            SHIPMENT_DELIVERED_V1 to 6,
        )

    private val VERSIONED = Regex("""^(.+)\.v(\d+)$""")

    fun dltOf(topic: String): String = topic + DLT_SUFFIX

    fun withDlt(vararg consumed: String): Map<String, Int> =
        consumed.distinct().fold(emptyMap()) { acc, topic ->
            val partitions = requireNotNull(PARTITIONS[topic]) { "계약에 없는 토픽이다: $topic" }
            acc + mapOf(topic to partitions, dltOf(topic) to partitions)
        }

    fun eventTypeOf(topic: String): String = requireVersioned(topic).groupValues[1]

    fun schemaVersionOf(topic: String): Int = requireVersioned(topic).groupValues[2].toInt()

    private fun requireVersioned(topic: String): MatchResult =
        requireNotNull(VERSIONED.matchEntire(topic)) { "토픽 이름이 `commerce.<context>.<subject>.<event>.v<N>` 형식이 아니다: $topic" }
}
