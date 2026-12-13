package com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.promotion

import com.gijun.commerce.display.application.dto.condition.AdminDisplayListCondition
import com.gijun.commerce.display.application.dto.condition.VisiblePromotionCondition
import com.gijun.commerce.display.application.port.outbound.persistence.PromotionCommandPersistencePort
import com.gijun.commerce.display.application.port.outbound.persistence.PromotionQueryPersistencePort
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.vo.AdminDisplayCursor
import com.gijun.commerce.display.domain.promotion.model.PromotionModel
import com.gijun.commerce.display.domain.promotion.vo.PromotionId
import java.util.UUID
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.singleOrNull
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.core.lessEq
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update
import org.springframework.stereotype.Component

@Component
class PromotionQueryPersistenceAdapter : PromotionQueryPersistencePort {
    override suspend fun findVisible(condition: VisiblePromotionCondition): List<PromotionModel> =
        PromotionTable
            .selectAll()
            .where {
                (PromotionTable.status eq DisplayStatus.PUBLISHED) and
                    (PromotionTable.placement eq condition.placement) and
                    (PromotionTable.startsAt lessEq condition.now) and
                    (PromotionTable.endsAt greater condition.now)
            }.orderBy(
                PromotionTable.displayOrder to SortOrder.ASC,
                PromotionTable.startsAt to SortOrder.DESC,
                PromotionTable.promotionId to SortOrder.ASC,
            ).limit(condition.limit)
            .map(PromotionTable::toModel)
            .toList()

    override suspend fun findAll(condition: AdminDisplayListCondition): List<PromotionModel> {
        val conditions =
            listOfNotNull(
                condition.status?.let { PromotionTable.status eq it },
                condition.cursor?.let(::afterCreated),
            )
        return PromotionTable
            .selectAll()
            .apply { if (conditions.isNotEmpty()) where { conditions.reduce { all, condition -> all and condition } } }
            .orderBy(PromotionTable.createdAt to SortOrder.DESC, PromotionTable.promotionId to SortOrder.DESC)
            .limit(condition.limit)
            .map(PromotionTable::toModel)
            .toList()
    }

    private fun afterCreated(cursor: AdminDisplayCursor): Op<Boolean> =
        (PromotionTable.createdAt less cursor.createdAt) or
            ((PromotionTable.createdAt eq cursor.createdAt) and (PromotionTable.promotionId less cursor.id))
}

@Component
class PromotionCommandPersistenceAdapter : PromotionCommandPersistencePort {
    override suspend fun nextPromotionId(): PromotionId = PromotionId(UUID.randomUUID().toString())

    override suspend fun findByIdForUpdate(promotionId: PromotionId): PromotionModel? =
        PromotionTable
            .selectAll()
            .where { PromotionTable.promotionId eq promotionId.value }
            .forUpdate()
            .map(PromotionTable::toModel)
            .singleOrNull()

    override suspend fun insert(promotion: PromotionModel) {
        PromotionTable.insert { assign(it, promotion) }
    }

    override suspend fun updateStatus(
        promotion: PromotionModel,
        from: DisplayStatus,
    ): Boolean =
        PromotionTable.update({ (PromotionTable.promotionId eq promotion.promotionId.value) and (PromotionTable.status eq from) }) {
            it[status] = promotion.status
            it[updatedAt] = promotion.updatedAt
            it[updatedBy] = promotion.updatedBy.value
            it[publishedAt] = promotion.publishedAt
            it[endedAt] = promotion.endedAt
        } == 1
}
