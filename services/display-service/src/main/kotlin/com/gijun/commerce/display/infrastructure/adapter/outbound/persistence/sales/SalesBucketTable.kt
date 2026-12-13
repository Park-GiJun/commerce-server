package com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.sales

import com.gijun.commerce.display.domain.sales.enums.BucketGranularity
import com.gijun.commerce.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.Table

object SalesBucketTable : Table("sales_bucket") {
    val granularity = enumerationByName<BucketGranularity>("granularity", 8)
    val productId = varchar("product_id", 10)
    val bucketStart = instant("bucket_start")
    val quantity = long("quantity")

    override val primaryKey = PrimaryKey(granularity, productId, bucketStart)
}
