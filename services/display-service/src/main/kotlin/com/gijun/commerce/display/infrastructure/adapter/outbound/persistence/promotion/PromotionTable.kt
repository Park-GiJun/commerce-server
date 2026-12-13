package com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.promotion

import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.vo.DisplayOrder
import com.gijun.commerce.display.domain.display.vo.DisplayPeriod
import com.gijun.commerce.display.domain.display.vo.LinkUrl
import com.gijun.commerce.display.domain.promotion.enums.PromotionPlacement
import com.gijun.commerce.display.domain.promotion.model.PromotionModel
import com.gijun.commerce.display.domain.promotion.vo.PromotionId
import com.gijun.commerce.display.domain.promotion.vo.PromotionTitle
import com.gijun.commerce.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object PromotionTable : Table("promotion") {
    val promotionId = varchar("promotion_id", 36)
    val placement = enumerationByName<PromotionPlacement>("placement", 16)
    val title = varchar("title", 60)
    val imageUrl = varchar("image_url", 2048).nullable()
    val linkUrl = varchar("link_url", 2048).nullable()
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

    override val primaryKey = PrimaryKey(promotionId)

    fun toModel(row: ResultRow): PromotionModel =
        PromotionModel(
            promotionId = PromotionId(row[promotionId]),
            placement = row[placement],
            title = PromotionTitle(row[title]),
            imageUrl = row[imageUrl]?.let(::ImageUrl),
            linkUrl = row[linkUrl]?.let(::LinkUrl),
            period = DisplayPeriod(row[startsAt], row[endsAt]),
            displayOrder = DisplayOrder(row[displayOrder].toInt()),
            status = row[status],
            createdAt = row[createdAt],
            createdBy = UserId(row[createdBy]),
            updatedAt = row[updatedAt],
            updatedBy = UserId(row[updatedBy]),
            publishedAt = row[publishedAt],
            endedAt = row[endedAt],
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: PromotionModel,
    ) {
        statement[promotionId] = model.promotionId.value
        statement[placement] = model.placement
        statement[title] = model.title.value
        statement[imageUrl] = model.imageUrl?.value
        statement[linkUrl] = model.linkUrl?.value
        statement[startsAt] = model.period.startsAt
        statement[endsAt] = model.period.endsAt
        statement[displayOrder] = model.displayOrder.value.toShort()
        statement[status] = model.status
        statement[createdAt] = model.createdAt
        statement[createdBy] = model.createdBy.value
        statement[updatedAt] = model.updatedAt
        statement[updatedBy] = model.updatedBy.value
        statement[publishedAt] = model.publishedAt
        statement[endedAt] = model.endedAt
    }
}
