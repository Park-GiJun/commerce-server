package com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.sales

import com.gijun.commerce.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.Table

object MemberPurchaseTable : Table("member_purchase") {
    val userId = varchar("user_id", 36)
    val productId = varchar("product_id", 10)
    val quantity = long("quantity")
    val firstPaidAt = instant("first_paid_at")
    val lastPaidAt = instant("last_paid_at")

    override val primaryKey = PrimaryKey(userId, productId)
}
