package com.gijun.commerce.display.infrastructure.adapter.inbound.message

import com.gijun.commerce.contracts.CommerceTopics
import com.gijun.commerce.contracts.ContractJson
import com.gijun.commerce.contracts.EventEnvelope
import com.gijun.commerce.contracts.EventIds
import com.gijun.commerce.contracts.message.ProductPublishedV1
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.display.application.dto.command.ApplyProductPublishedCommand
import com.gijun.commerce.display.application.port.inbound.ApplyProductPublishedUseCase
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
        val received = mutableListOf<ApplyProductPublishedCommand>()
        var failure: Exception? = null
        val useCase =
            object : ApplyProductPublishedUseCase {
                override suspend fun applyProductPublished(command: ApplyProductPublishedCommand) {
                    received += command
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
        }

        test("공개 이벤트를 사본으로 바꿔 넘기고 처리가 끝난 뒤 ack 한다") {
            val ack = CountingAcknowledgment()

            listener.onProductPublished(record(envelope()), ack)

            val command = received.single()
            command.eventId shouldBe EventIds.productPublished(ProductId("P0001"))
            command.copy.productId shouldBe ProductId("P0001")
            command.copy.name shouldBe "Takt Arie"
            command.copy.price shouldBe Money(129_000)
            command.copy.imageUrl shouldBe ImageUrl("/images/products/arie.webp")
            command.copy.categoryId shouldBe CategoryId("C0003")
            command.copy.publishedAt shouldBe publishedAt
            ack.count shouldBe 1
        }

        test("분류 · 이미지 필드가 없는 레코드는 null 로 읽는다") {
            val json =
                """{"eventId":"e-1","eventType":"${CommerceTopics.eventTypeOf(topic)}","schemaVersion":1,""" +
                    """"occurredAt":"$publishedAt","producer":"catalog-service",""" +
                    """"payload":{"productId":"P0002","name":"머그컵","price":12000,"publishedAt":"$publishedAt","later":"모르는 필드"}}"""
            val ack = CountingAcknowledgment()

            listener.onProductPublished(record(json), ack)

            received.single().eventId shouldBe "e-1"
            received.single().copy.categoryId shouldBe null
            received.single().copy.imageUrl shouldBe null
            ack.count shouldBe 1
        }

        test("읽을 수 없는 레코드는 계약 위반이고 ack 하지 않으며 유스케이스를 부르지 않는다") {
            val wrongType = envelope().replace(CommerceTopics.eventTypeOf(topic), "order.order.paid")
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
            val ack = CountingAcknowledgment()

            shouldThrow<IllegalStateException> { listener.onProductPublished(record(envelope()), ack) }

            received.size shouldBe 1
            ack.count shouldBe 0
        }
    })
