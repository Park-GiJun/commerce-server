package com.gijun.commerce.contracts

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

@DisplayName("토픽 계약")
class CommerceTopicsTest :
    FunSpec({
        test("eventType 은 토픽 이름에서 .v<N> 을 뺀 것이다") {
            CommerceTopics.eventTypeOf("sample.thing.happened.v1") shouldBe "sample.thing.happened"
        }

        test("schemaVersion 은 토픽의 v<N> 과 같다") {
            CommerceTopics.schemaVersionOf("sample.thing.happened.v2") shouldBe 2
        }

        test("버전이 없는 토픽 이름은 받지 않는다") {
            shouldThrow<IllegalArgumentException> { CommerceTopics.eventTypeOf("sample.thing.happened") }
        }

        test("DLT 이름은 spring-kafka 기본 접미사를 붙인 것이다") {
            CommerceTopics.dltOf("sample.thing.happened.v1") shouldBe "sample.thing.happened.v1.DLT"
        }

        test("모든 토픽 상수에 파티션 수가 정해져 있다") {
            val declared =
                CommerceTopics::class.java.declaredFields
                    .filter { it.type == String::class.java && it.name.endsWith("_V1") }
                    .map { it.get(null) as String }
                    .toSet()

            CommerceTopics.PARTITIONS.keys shouldBe declared
        }

        test("파티션 수는 F001 §7 의 표와 같다") {
            CommerceTopics.PARTITIONS shouldBe
                mapOf(
                    "commerce.catalog.product.published.v1" to 3,
                    "commerce.order.order.placed.v1" to 6,
                    "commerce.inventory.reservation.reserved.v1" to 6,
                    "commerce.inventory.reservation.rejected.v1" to 6,
                    "commerce.order.order.confirmed.v1" to 6,
                    "commerce.payment.payment.approved.v1" to 6,
                    "commerce.payment.payment.declined.v1" to 6,
                    "commerce.order.order.paid.v1" to 6,
                    "commerce.order.order.cancelled.v1" to 6,
                    "commerce.shipping.shipment.shipped.v1" to 6,
                    "commerce.shipping.shipment.delivered.v1" to 6,
                )
        }

        test("모든 토픽은 공유 브로커에서 겹치지 않게 commerce. 로 시작한다") {
            CommerceTopics.PARTITIONS.keys.filterNot { it.startsWith("commerce.") } shouldBe emptyList()
        }

        test("withDlt 는 토픽과 그 DLT 를 같은 파티션 수로 낸다") {
            CommerceTopics.withDlt(CommerceTopics.ORDER_PAID_V1) shouldBe
                mapOf(
                    "commerce.order.order.paid.v1" to 6,
                    "commerce.order.order.paid.v1.DLT" to 6,
                )
        }

        test("withDlt 는 여러 토픽을 각자의 파티션 수로 낸다") {
            CommerceTopics.withDlt(CommerceTopics.PRODUCT_PUBLISHED_V1, CommerceTopics.ORDER_PLACED_V1) shouldBe
                mapOf(
                    "commerce.catalog.product.published.v1" to 3,
                    "commerce.catalog.product.published.v1.DLT" to 3,
                    "commerce.order.order.placed.v1" to 6,
                    "commerce.order.order.placed.v1.DLT" to 6,
                )
        }

        test("withDlt 에 같은 토픽을 두 번 주면 한 쌍만 낸다") {
            CommerceTopics.withDlt(CommerceTopics.ORDER_PAID_V1, CommerceTopics.ORDER_PAID_V1).size shouldBe 2
        }

        test("withDlt 는 계약에 없는 토픽을 받지 않는다") {
            val e = shouldThrow<IllegalArgumentException> { CommerceTopics.withDlt("sample.thing.happened.v1") }
            e.message shouldContain "sample.thing.happened.v1"
        }

        test("withDlt 에 아무것도 주지 않으면 빈 맵이다") {
            CommerceTopics.withDlt() shouldBe emptyMap()
        }
    })
