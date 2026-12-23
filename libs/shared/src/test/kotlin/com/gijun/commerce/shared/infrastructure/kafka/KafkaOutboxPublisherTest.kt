package com.gijun.commerce.shared.infrastructure.kafka

import com.gijun.commerce.shared.infrastructure.persistence.outbox.OutboxId
import com.gijun.commerce.shared.infrastructure.persistence.outbox.OutboxRow
import io.kotest.assertions.nondeterministic.eventually
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import java.time.Instant
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds
import org.apache.kafka.clients.producer.MockProducer
import org.apache.kafka.common.serialization.StringSerializer
import org.springframework.kafka.core.KafkaProducerException
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.mock.MockProducerFactory

@DisplayName("Kafka outbox 발행기")
class KafkaOutboxPublisherTest :
    FunSpec({
        val row =
            OutboxRow(
                OutboxId(1),
                "catalog.product.published.v1",
                "TRDA",
                """{"eventId":"listing-listed:TRDA"}""",
                Instant.parse("2026-11-23T03:00:00Z"),
            )

        fun producer(): MockProducer<String, String> = MockProducer(false, null, StringSerializer(), StringSerializer())

        fun publisher(producer: MockProducer<String, String>): KafkaOutboxPublisher =
            KafkaOutboxPublisher(KafkaTemplate(MockProducerFactory<String, String> { producer }))

        fun sending(producer: MockProducer<String, String>): CompletableFuture<Void> =
            CompletableFuture.runAsync { publisher(producer).publish(row) }

        test("행의 topic · key · payload 를 그대로 보낸다") {
            val producer = producer()
            val sending = sending(producer)

            eventually(5.seconds) { producer.history().size shouldBe 1 }
            producer.completeNext()
            sending.get(5, TimeUnit.SECONDS)

            val record = producer.history().single()
            record.topic() shouldBe row.topic
            record.key() shouldBe row.key
            record.value() shouldBe row.payload
        }

        test("ack 가 오기 전에는 돌아오지 않는다") {
            val producer = producer()
            val sending = sending(producer)

            eventually(5.seconds) { producer.history().size shouldBe 1 }
            Thread.sleep(100)
            sending.isDone shouldBe false
            producer.completeNext()
            sending.get(5, TimeUnit.SECONDS)
        }

        test("브로커가 실패를 돌려주면 예외가 난다") {
            val producer = producer()
            val sending = sending(producer)

            eventually(5.seconds) { producer.history().size shouldBe 1 }
            producer.errorNext(RuntimeException("broker down"))

            shouldThrow<ExecutionException> { sending.get(5, TimeUnit.SECONDS) }.cause.shouldBeInstanceOf<KafkaProducerException>()
        }
    })
