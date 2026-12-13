package com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.productcopy

import com.gijun.commerce.display.domain.productcopy.enums.BackfillSource
import com.gijun.commerce.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.Table

object ProductCopyBackfillTable : Table("product_copy_backfill") {
    val backfillSource = enumerationByName<BackfillSource>("source", 32)
    val nextCursor = text("next_cursor").nullable()
    val startedAt = instant("started_at")
    val completedAt = instant("completed_at").nullable()

    override val primaryKey = PrimaryKey(backfillSource)
}
