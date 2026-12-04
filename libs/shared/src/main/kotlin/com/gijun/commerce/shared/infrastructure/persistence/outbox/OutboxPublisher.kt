package com.gijun.commerce.shared.infrastructure.persistence.outbox

fun interface OutboxPublisher {
    suspend fun publish(row: OutboxRow)
}
