package com.gijun.commerce.contracts

import com.gijun.commerce.contracts.message.ProductPublishedV1
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.time.Instant

@DisplayName("이벤트 계약 스냅샷")
class ContractSnapshotTest :
    FunSpec({
        val at = Instant.parse("2026-12-11T03:00:00.120Z")

        fun snapshot(topic: String): String =
            requireNotNull(ContractSnapshotTest::class.java.getResource("/snapshots/$topic.json")) {
                "스냅샷 파일이 없다: snapshots/$topic.json"
            }.readText()

        fun edited(
            topic: String,
            old: String,
            new: String,
        ): String {
            val original = snapshot(topic)
            val changed = original.replace(old, new)
            changed shouldNotBe original
            return changed
        }

        fun writtenTree(envelope: EventEnvelope<*>) = ContractJson.mapper.readTree(ContractJson.write(envelope))

        fun snapshotTree(topic: String) = ContractJson.mapper.readTree(snapshot(topic))

        val productId = ProductId("P0001")
        val published =
            EventEnvelope.forTopic(
                topic = CommerceTopics.PRODUCT_PUBLISHED_V1,
                eventId = EventIds.productPublished(productId),
                occurredAt = at,
                producer = "catalog-service",
                payload =
                    ProductPublishedV1(
                        productId = productId,
                        name = "무선 키보드",
                        price = Money(39_000),
                        imageUrl = ImageUrl("/images/uploads/keyboard.webp"),
                        categoryId = CategoryId("C0003"),
                        publishedAt = at,
                    ),
            )

        test("commerce.catalog.product.published.v1 을 쓰면 스냅샷과 같다") {
            writtenTree(published) shouldBe snapshotTree(CommerceTopics.PRODUCT_PUBLISHED_V1)
        }

        test("commerce.catalog.product.published.v1 스냅샷을 읽으면 원래 이벤트와 같다") {
            ContractJson.readEnvelope<ProductPublishedV1>(snapshot(CommerceTopics.PRODUCT_PUBLISHED_V1)) shouldBe published
        }

        test("commerce.catalog.product.published.v1 에 모르는 필드가 더 있으면 무시하고 읽는다") {
            val withExtra = edited(CommerceTopics.PRODUCT_PUBLISHED_V1, "\"price\":", "\"newField\": \"x\", \"price\":")

            ContractJson.readEnvelope<ProductPublishedV1>(withExtra) shouldBe published
        }

        test("commerce.catalog.product.published.v1 에 imageUrl 이 없으면 null 로 읽는다") {
            val withoutImageUrl =
                edited(CommerceTopics.PRODUCT_PUBLISHED_V1, "\"imageUrl\": \"/images/uploads/keyboard.webp\",", "")

            ContractJson.readEnvelope<ProductPublishedV1>(withoutImageUrl).payload shouldBe published.payload.copy(imageUrl = null)
        }

        test("commerce.catalog.product.published.v1 의 imageUrl 이 null 이면 null 로 읽는다") {
            val nullImageUrl =
                edited(CommerceTopics.PRODUCT_PUBLISHED_V1, "\"imageUrl\": \"/images/uploads/keyboard.webp\"", "\"imageUrl\": null")

            ContractJson.readEnvelope<ProductPublishedV1>(nullImageUrl).payload shouldBe published.payload.copy(imageUrl = null)
        }

        test("commerce.catalog.product.published.v1 의 imageUrl 이 없으면 null 로 쓴다") {
            val withoutImage = published.copy(payload = published.payload.copy(imageUrl = null))

            writtenTree(withoutImage).get("payload").get("imageUrl").isNull shouldBe true
        }

        test("commerce.catalog.product.published.v1 에 categoryId 가 없으면 null 로 읽는다") {
            val withoutCategoryId = edited(CommerceTopics.PRODUCT_PUBLISHED_V1, "\"categoryId\": \"C0003\",", "")

            ContractJson.readEnvelope<ProductPublishedV1>(withoutCategoryId).payload shouldBe published.payload.copy(categoryId = null)
        }

        test("commerce.catalog.product.published.v1 에 price 가 없으면 읽지 못한다") {
            val withoutPrice = edited(CommerceTopics.PRODUCT_PUBLISHED_V1, "\"price\": 39000,", "")

            shouldThrowAny { ContractJson.readEnvelope<ProductPublishedV1>(withoutPrice) }
        }

        test("commerce.catalog.product.published.v1 의 price 가 null 이면 0 으로 읽지 않고 읽지 못한다") {
            val nullPrice = edited(CommerceTopics.PRODUCT_PUBLISHED_V1, "\"price\": 39000", "\"price\": null")

            shouldThrowAny { ContractJson.readEnvelope<ProductPublishedV1>(nullPrice) }
        }

        test("commerce.catalog.product.published.v1 의 productId 형식이 틀리면 읽지 못한다") {
            val badProductId =
                edited(CommerceTopics.PRODUCT_PUBLISHED_V1, "\"productId\": \"P0001\"", "\"productId\": \"X0001\"")

            shouldThrowAny { ContractJson.readEnvelope<ProductPublishedV1>(badProductId) }
        }

        test("commerce.catalog.product.published.v1 의 price 가 0 이면 읽지 못한다") {
            val zeroPrice = edited(CommerceTopics.PRODUCT_PUBLISHED_V1, "\"price\": 39000", "\"price\": 0")

            shouldThrowAny { ContractJson.readEnvelope<ProductPublishedV1>(zeroPrice) }
        }

        test("ProductPublishedV1 은 이름이 비었거나 가격이 0 이면 만들 수 없다") {
            shouldThrow<IllegalArgumentException> { published.payload.copy(name = "") }
            shouldThrow<IllegalArgumentException> { published.payload.copy(name = "   ") }
            shouldThrow<IllegalArgumentException> { published.payload.copy(price = Money.ZERO) }
            published.payload.copy(price = Money(1)).price shouldBe Money(1)
        }
    })
