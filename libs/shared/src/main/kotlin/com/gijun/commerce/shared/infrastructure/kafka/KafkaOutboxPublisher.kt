package com.gijun.commerce.shared.infrastructure.kafka

import com.gijun.commerce.shared.infrastructure.persistence.outbox.OutboxPublisher
import com.gijun.commerce.shared.infrastructure.persistence.outbox.OutboxRow
import java.util.concurrent.CompletionException
import org.springframework.kafka.core.KafkaOperations

class KafkaOutboxPublisher(
    private val kafka: KafkaOperations<String, String>,
) : OutboxPublisher {
    override fun publish(row: OutboxRow) {
        try {
            kafka.send(row.topic, row.key, row.payload).join()
        } catch (failure: CompletionException) {
            throw failure.cause ?: failure
        }
    }
}
