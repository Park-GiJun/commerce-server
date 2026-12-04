package com.gijun.commerce.shared.application.port.outbound

interface ProcessedEventPersistencePort {
    suspend fun markProcessed(
        consumer: String,
        eventId: String,
    ): Boolean
}
