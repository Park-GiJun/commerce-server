package com.gijun.commerce.inventory.infrastructure.adapter.inbound.message

import com.gijun.commerce.contracts.CommerceTopics
import com.gijun.commerce.contracts.ContractJson
import com.gijun.commerce.contracts.EventEnvelope
import com.gijun.commerce.contracts.message.ProductPublishedV1
import com.gijun.commerce.inventory.application.dto.command.CreateStockItemCommand
import com.gijun.commerce.inventory.application.port.inbound.CreateStockItemUseCase
import com.gijun.commerce.shared.infrastructure.kafka.ContractViolationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.slf4j.MDCContext
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.kafka.support.Acknowledgment
import org.springframework.stereotype.Component
import tools.jackson.core.JacksonException

@Component
class ProductPublishedMessageListener(
    private val createStockItemUseCase: CreateStockItemUseCase,
) {
    @KafkaListener(topics = [CommerceTopics.PRODUCT_PUBLISHED_V1])
    fun onProductPublished(
        record: ConsumerRecord<String, String?>,
        acknowledgment: Acknowledgment,
    ) {
        val command = commandOf(record)
        runBlocking(MDCContext()) { createStockItemUseCase.createStockItem(command) }
        acknowledgment.acknowledge()
    }

    private fun commandOf(record: ConsumerRecord<String, String?>): CreateStockItemCommand {
        val envelope = envelopeOf(record)
        if (envelope.eventType != EVENT_TYPE || envelope.schemaVersion != SCHEMA_VERSION) {
            throw ContractViolationException(
                "product.published 가 아닌 레코드다: eventType=${envelope.eventType} schemaVersion=${envelope.schemaVersion} ${at(record)}",
            )
        }
        return try {
            CreateStockItemCommand(eventId = envelope.eventId, productId = envelope.payload.productId)
        } catch (e: IllegalArgumentException) {
            throw ContractViolationException("product.published 의 값이 계약과 다르다: ${at(record)}", e)
        }
    }

    private fun envelopeOf(record: ConsumerRecord<String, String?>): EventEnvelope<ProductPublishedV1> {
        val value = record.value() ?: throw ContractViolationException("값이 없는 레코드다: ${at(record)}")
        return try {
            ContractJson.readEnvelope<ProductPublishedV1>(value)
        } catch (e: JacksonException) {
            throw ContractViolationException("product.published 를 읽을 수 없다: ${at(record)}", e)
        } catch (e: IllegalArgumentException) {
            throw ContractViolationException("product.published 를 읽을 수 없다: ${at(record)}", e)
        }
    }

    private fun at(record: ConsumerRecord<*, *>): String =
        "topic=${record.topic()} partition=${record.partition()} offset=${record.offset()}"

    private companion object {
        val EVENT_TYPE = CommerceTopics.eventTypeOf(CommerceTopics.PRODUCT_PUBLISHED_V1)
        val SCHEMA_VERSION = CommerceTopics.schemaVersionOf(CommerceTopics.PRODUCT_PUBLISHED_V1)
    }
}
