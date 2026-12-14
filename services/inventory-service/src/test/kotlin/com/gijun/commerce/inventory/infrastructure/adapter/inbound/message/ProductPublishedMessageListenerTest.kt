package com.gijun.commerce.inventory.infrastructure.adapter.inbound.message

import com.gijun.commerce.contracts.CommerceTopics
import com.gijun.commerce.contracts.ContractJson
import com.gijun.commerce.contracts.EventEnvelope
import com.gijun.commerce.contracts.EventIds
import com.gijun.commerce.contracts.message.ProductPublishedV1
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.inventory.application.dto.command.CreateStockItemCommand
import com.gijun.commerce.inventory.application.port.inbound.CreateStockItemUseCase
import com.gijun.commerce.shared.infrastructure.kafka.ContractViolationException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import java.time.Instant
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.springframework.kafka.support.Acknowledgment

private class CountingAcknowledgment : Acknowledgment {
    var count = 0

    override fun acknowledge() {
        count++
    }
}

@DisplayName("상품 공개 이벤트 리스너")
class ProductPublishedMessageListenerTest :
    FunSpec({
        val publishedAt = Instant.parse("2026-12-05T01:02:03.123456Z")
        val topic = CommerceTopics.PRODUCT_PUBLISHED_V1
        val received = mutableListOf<CreateStockItemCommand>()
        var failure: Exception? = null
        var ackCountWhenCalled = -1
        var currentAck = CountingAcknowledgment()
        val useCase =
            object : CreateStockItemUseCase {
                override suspend fun createStockItem(command: CreateStockItemCommand) {
                    received += command
                    ackCountWhenCalled = currentAck.count
                    failure?.let { throw it }
                }
            }
        val listener = ProductPublishedMessageListener(useCase)

        fun envelope(
            payload: ProductPublishedV1 =
                ProductPublishedV1(
                    productId = ProductId("P0001"),
                    name = "Takt Arie",
                    price = Money(129_000),
                    imageUrl = ImageUrl("/images/products/arie.webp"),
                    categoryId = CategoryId("C0003"),
                    publishedAt = publishedAt,
                ),
        ): String =
            ContractJson.write(
                EventEnvelope.forTopic(
                    topic = topic,
                    eventId = EventIds.productPublished(payload.productId),
                    occurredAt = publishedAt,
                    producer = "catalog-service",
                    payload = payload,
                ),
            )

        fun record(value: String?) = ConsumerRecord<String, String?>(topic, 0, 7L, "P0001", value)

        beforeTest {
            received.clear()
            failure = null
            ackCountWhenCalled = -1
            currentAck = CountingAcknowledgment()
        }

        test("공개 이벤트의 eventId 와 상품 번호를 넘기고 처리가 끝난 뒤 ack 한다") {
            listener.onProductPublished(record(envelope()), currentAck)

            received.single() shouldBe
                CreateStockItemCommand(
                    eventId = EventIds.productPublished(ProductId("P0001")),
                    productId = ProductId("P0001"),
                )
            ackCountWhenCalled shouldBe 0
            currentAck.count shouldBe 1
        }

        test("분류 · 이미지 필드가 없고 모르는 필드가 있는 레코드도 받는다") {
            val json =
                """{"eventId":"e-1","eventType":"${CommerceTopics.eventTypeOf(topic)}","schemaVersion":1,""" +
                    """"occurredAt":"$publishedAt","producer":"catalog-service",""" +
                    """"payload":{"productId":"P0002","name":"머그컵","price":12000,"publishedAt":"$publishedAt","later":"모르는 필드"}}"""

            listener.onProductPublished(record(json), currentAck)

            received.single() shouldBe CreateStockItemCommand(eventId = "e-1", productId = ProductId("P0002"))
            currentAck.count shouldBe 1
        }

        test("읽을 수 없는 레코드는 계약 위반이고 ack 하지 않으며 유스케이스를 부르지 않는다") {
            val wrongType = envelope().replace(CommerceTopics.eventTypeOf(topic), "order.order.paid")
            val wrongVersion = envelope().replace("\"schemaVersion\":1", "\"schemaVersion\":2")
            val blankEventId = envelope().replace(EventIds.productPublished(ProductId("P0001")), " ")
            val broken =
                listOf(
                    null,
                    "",
                    "{",
                    """{"eventId":"e-1"}""",
                    envelope().replace("\"P0001\"", "\"mug\""),
                    envelope().replace("129000", "0"),
                    envelope().replace("\"Takt Arie\"", "\"  \""),
                    wrongType,
                    wrongVersion,
                    blankEventId,
                )

            broken.forEach { value ->
                val ack = CountingAcknowledgment()
                shouldThrow<ContractViolationException> { listener.onProductPublished(record(value), ack) }
                ack.count shouldBe 0
            }
            received.shouldBeEmpty()
        }

        test("처리가 실패하면 예외를 그대로 올리고 ack 하지 않는다") {
            failure = IllegalStateException("DB에 쓰지 못했다")

            shouldThrow<IllegalStateException> { listener.onProductPublished(record(envelope()), currentAck) }

            received.size shouldBe 1
            currentAck.count shouldBe 0
        }
    })
