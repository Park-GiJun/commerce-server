package com.gijun.commerce.shared.infrastructure.persistence.outbox

fun interface OutboxPublisher {
    fun publish(row: OutboxRow)
}
