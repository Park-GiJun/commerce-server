package com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.exhibition

import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.Table

object ExhibitionTable : Table("exhibition") {
    val exhibitionId = varchar("exhibition_id", 36)
    val title = varchar("title", 60)
    val description = varchar("description", 500)
    val startsAt = instant("starts_at")
    val endsAt = instant("ends_at")
    val displayOrder = short("display_order")
    val status = enumerationByName<DisplayStatus>("status", 16)
    val createdAt = instant("created_at")
    val createdBy = varchar("created_by", 36)
    val updatedAt = instant("updated_at")
    val updatedBy = varchar("updated_by", 36)
    val publishedAt = instant("published_at").nullable()
    val endedAt = instant("ended_at").nullable()

    override val primaryKey = PrimaryKey(exhibitionId)
}
