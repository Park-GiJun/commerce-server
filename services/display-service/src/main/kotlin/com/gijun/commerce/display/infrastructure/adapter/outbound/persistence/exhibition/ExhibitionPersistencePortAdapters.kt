package com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.exhibition

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.display.application.dto.condition.AdminDisplayListCondition
import com.gijun.commerce.display.application.dto.condition.VisibleExhibitionCondition
import com.gijun.commerce.display.application.port.outbound.persistence.ExhibitionCommandPersistencePort
import com.gijun.commerce.display.application.port.outbound.persistence.ExhibitionQueryPersistencePort
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.vo.AdminDisplayCursor
import com.gijun.commerce.display.domain.exhibition.model.ExhibitionModel
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionId
import java.util.UUID
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.core.lessEq
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update
import org.springframework.stereotype.Component

private suspend fun withProducts(rows: List<ResultRow>): List<ExhibitionModel> {
    if (rows.isEmpty()) return emptyList()
    val productIds =
        ExhibitionProductTable
            .selectAll()
            .where { ExhibitionProductTable.exhibitionId inList rows.map { it[ExhibitionTable.exhibitionId] } }
            .orderBy(ExhibitionProductTable.exhibitionId to SortOrder.ASC, ExhibitionProductTable.position to SortOrder.ASC)
            .toList()
            .groupBy({ it[ExhibitionProductTable.exhibitionId] }, { ProductId(it[ExhibitionProductTable.productId]) })
    return rows.map { ExhibitionTable.toModel(it, productIds[it[ExhibitionTable.exhibitionId]].orEmpty()) }
}

@Component
class ExhibitionQueryPersistenceAdapter : ExhibitionQueryPersistencePort {
    override suspend fun findVisible(condition: VisibleExhibitionCondition): List<ExhibitionModel> =
        withProducts(
            ExhibitionTable
                .selectAll()
                .where {
                    (ExhibitionTable.status eq DisplayStatus.PUBLISHED) and
                        (ExhibitionTable.startsAt lessEq condition.now) and
                        (ExhibitionTable.endsAt greater condition.now)
                }.orderBy(
                    ExhibitionTable.displayOrder to SortOrder.ASC,
                    ExhibitionTable.startsAt to SortOrder.DESC,
                    ExhibitionTable.exhibitionId to SortOrder.ASC,
                ).limit(condition.limit)
                .toList(),
        )

    override suspend fun findById(exhibitionId: ExhibitionId): ExhibitionModel? =
        withProducts(
            ExhibitionTable
                .selectAll()
                .where { ExhibitionTable.exhibitionId eq exhibitionId.value }
                .toList(),
        ).singleOrNull()

    override suspend fun findAll(condition: AdminDisplayListCondition): List<ExhibitionModel> {
        val conditions =
            listOfNotNull(
                condition.status?.let { ExhibitionTable.status eq it },
                condition.cursor?.let(::afterCreated),
            )
        return withProducts(
            ExhibitionTable
                .selectAll()
                .apply { if (conditions.isNotEmpty()) where { conditions.reduce { all, condition -> all and condition } } }
                .orderBy(ExhibitionTable.createdAt to SortOrder.DESC, ExhibitionTable.exhibitionId to SortOrder.DESC)
                .limit(condition.limit)
                .toList(),
        )
    }

    private fun afterCreated(cursor: AdminDisplayCursor): Op<Boolean> =
        (ExhibitionTable.createdAt less cursor.createdAt) or
            ((ExhibitionTable.createdAt eq cursor.createdAt) and (ExhibitionTable.exhibitionId less cursor.id))
}

@Component
class ExhibitionCommandPersistenceAdapter : ExhibitionCommandPersistencePort {
    override suspend fun nextExhibitionId(): ExhibitionId = ExhibitionId(UUID.randomUUID().toString())

    override suspend fun findByIdForUpdate(exhibitionId: ExhibitionId): ExhibitionModel? =
        withProducts(
            ExhibitionTable
                .selectAll()
                .where { ExhibitionTable.exhibitionId eq exhibitionId.value }
                .forUpdate()
                .toList(),
        ).singleOrNull()

    override suspend fun insert(exhibition: ExhibitionModel) {
        ExhibitionTable.insert { assign(it, exhibition) }
        exhibition.products.productIds.forEachIndexed { index, productId ->
            ExhibitionProductTable.insert {
                it[exhibitionId] = exhibition.exhibitionId.value
                it[position] = (index + 1).toShort()
                it[ExhibitionProductTable.productId] = productId.value
            }
        }
    }

    override suspend fun updateStatus(
        exhibition: ExhibitionModel,
        from: DisplayStatus,
    ): Boolean =
        ExhibitionTable.update({
            (ExhibitionTable.exhibitionId eq exhibition.exhibitionId.value) and (ExhibitionTable.status eq from)
        }) {
            it[status] = exhibition.status
            it[updatedAt] = exhibition.updatedAt
            it[updatedBy] = exhibition.updatedBy.value
            it[publishedAt] = exhibition.publishedAt
            it[endedAt] = exhibition.endedAt
        } == 1
}
