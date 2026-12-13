package com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.exhibition

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.vo.DisplayOrder
import com.gijun.commerce.display.domain.display.vo.DisplayPeriod
import com.gijun.commerce.display.domain.exhibition.model.ExhibitionModel
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionDescription
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionId
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionProducts
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionTitle
import com.gijun.commerce.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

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

    fun toModel(
        row: ResultRow,
        productIds: List<ProductId>,
    ): ExhibitionModel =
        ExhibitionModel(
            exhibitionId = ExhibitionId(row[exhibitionId]),
            title = ExhibitionTitle(row[title]),
            description = ExhibitionDescription(row[description]),
            period = DisplayPeriod(row[startsAt], row[endsAt]),
            displayOrder = DisplayOrder(row[displayOrder].toInt()),
            products = ExhibitionProducts(productIds),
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
        model: ExhibitionModel,
    ) {
        statement[exhibitionId] = model.exhibitionId.value
        statement[title] = model.title.value
        statement[description] = model.description.value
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
