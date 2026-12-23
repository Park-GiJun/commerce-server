package com.gijun.commerce.shared.application.port.outbound

interface ProcessedEventPersistencePort {
    fun markProcessed(
        consumer: String,
        eventId: String,
    ): Boolean
}
