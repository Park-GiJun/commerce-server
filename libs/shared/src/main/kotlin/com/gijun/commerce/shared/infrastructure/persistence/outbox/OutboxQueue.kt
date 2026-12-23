package com.gijun.commerce.shared.infrastructure.persistence.outbox

import java.time.Instant
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.isNull
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update

class OutboxQueue {
    fun unsent(limit: Int): List<OutboxRow> {
        require(limit > 0) { "limit 은 1 이상이어야 한다: $limit" }
        return OutboxTable
            .selectAll()
            .where { OutboxTable.sentAt.isNull() }
            .orderBy(OutboxTable.id, SortOrder.ASC)
            .limit(limit)
            .map { it.toRow() }
    }

    fun markSent(
        ids: List<OutboxId>,
        at: Instant,
    ): Int {
        if (ids.isEmpty()) return 0
        return OutboxTable.update({ (OutboxTable.id inList ids.map { it.value }) and OutboxTable.sentAt.isNull() }) {
            it[sentAt] = at
        }
    }

    private fun ResultRow.toRow(): OutboxRow =
        OutboxRow(
            id = OutboxId(this[OutboxTable.id]),
            topic = this[OutboxTable.topic],
            key = this[OutboxTable.msgKey],
            payload = this[OutboxTable.payload],
            createdAt = this[OutboxTable.createdAt],
        )
}
