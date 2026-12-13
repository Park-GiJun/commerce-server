package com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.exhibition

import org.jetbrains.exposed.v1.core.Table

object ExhibitionProductTable : Table("exhibition_product") {
    val exhibitionId = varchar("exhibition_id", 36)
    val position = short("position")
    val productId = varchar("product_id", 10)

    override val primaryKey = PrimaryKey(exhibitionId, position)
}
