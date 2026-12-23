package com.gijun.commerce.catalog.application.handler

import com.gijun.commerce.catalog.application.dto.command.CreateProductCommand
import com.gijun.commerce.catalog.application.dto.command.PublishProductCommand
import com.gijun.commerce.catalog.application.dto.result.PublishProductResult
import com.gijun.commerce.catalog.application.port.outbound.message.ProductMessagePort
import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.category.exception.CategoryInactiveException
import com.gijun.commerce.catalog.domain.category.exception.CategoryNotFoundException
import com.gijun.commerce.catalog.domain.category.exception.CategoryNotLeafException
import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.domain.product.exception.ProductNotFoundException
import com.gijun.commerce.catalog.domain.product.model.ProductModel
import com.gijun.commerce.catalog.domain.product.vo.ProductDescription
import com.gijun.commerce.catalog.domain.product.vo.ProductName
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.message.ProductMessageAdapter
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryCommandPersistenceAdapter
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.CREATED_AT
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.CREATED_BY
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.LEAF
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.MIDDLE
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.TOP
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.seedTree
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryTable
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product.ProductCommandPersistenceAdapter
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product.ProductFixtures
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product.ProductFixtures.PUBLISHED_AT
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product.ProductFixtures.insertProduct
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product.ProductTable
import com.gijun.commerce.contracts.ContractJson
import com.gijun.commerce.contracts.EventEnvelope
import com.gijun.commerce.contracts.message.ProductPublishedV1
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.shared.infrastructure.persistence.outbox.OutboxAppender
import com.gijun.commerce.shared.infrastructure.persistence.outbox.OutboxTable
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import java.time.Clock
import java.time.ZoneOffset
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update

@DisplayName("상품 명령 핸들러")
class ProductCommandHandlerTest :
    FunSpec({
        val now = CREATED_AT.plusSeconds(120)
        val actor = UserId("22222222-2222-4222-8222-222222222222")

        fun TestDatabase.handler() =
            ProductCommandHandler(
                transactions,
                CategoryCommandPersistenceAdapter(),
                ProductCommandPersistenceAdapter(),
                ProductMessageAdapter(OutboxAppender()),
                Clock.fixed(now, ZoneOffset.UTC),
            )

        fun publish(
            productId: String = "P0001",
            actorId: UserId = actor,
        ) = PublishProductCommand(ProductId(productId), actorId)

        fun TestDatabase.product(productId: String = "P0001"): ResultRow =
            transactions.read { ProductTable.selectAll().where { ProductTable.productId eq productId }.single() }

        fun TestDatabase.outbox(): List<ResultRow> =
            transactions.read { OutboxTable.selectAll().orderBy(OutboxTable.id to SortOrder.ASC).toList() }

        fun command(
            categoryId: String = LEAF,
            name: String = "흰 머그컵",
            description: String = "350ml",
            price: Long = 12_000,
            imageUrl: String? = "/images/mug.webp",
        ) = CreateProductCommand(
            CategoryId(categoryId),
            ProductName(name),
            ProductDescription(description),
            Money(price),
            imageUrl?.let(::ImageUrl),
            actor,
        )

        fun TestDatabase.count(): Long = transactions.read { ProductTable.selectAll().count() }

        fun TestDatabase.deactivate(categoryId: String) {
            transactions.write {
                CategoryTable.update({ CategoryTable.categoryId eq categoryId }) {
                    it[status] = CategoryStatus.INACTIVE
                    it[deactivatedAt] = now
                }
            }
        }

        test("활성 소분류에 등록하면 DRAFT 상품이 생기고 번호는 P0001 부터다. 등록한 · 고친 시각과 행위자는 명령의 것이다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                val handler = db.handler()

                val first = handler.createProduct(command())
                val second = handler.createProduct(command(name = "검은 머그컵", description = "", imageUrl = null))

                first.productId shouldBe ProductId("P0001")
                first.status shouldBe ProductStatus.DRAFT
                second.productId shouldBe ProductId("P0002")
                val row = db.transactions.read { ProductTable.selectAll().where { ProductTable.productId eq "P0001" }.single() }
                row[ProductTable.categoryId] shouldBe LEAF
                row[ProductTable.categoryDepth] shouldBe 3.toShort()
                row[ProductTable.name] shouldBe "흰 머그컵"
                row[ProductTable.description] shouldBe "350ml"
                row[ProductTable.price] shouldBe 12_000L
                row[ProductTable.imageUrl] shouldBe "/images/mug.webp"
                row[ProductTable.status] shouldBe ProductStatus.DRAFT
                row[ProductTable.createdAt] shouldBe now
                row[ProductTable.createdBy] shouldBe actor.value
                row[ProductTable.updatedAt] shouldBe now
                row[ProductTable.updatedBy] shouldBe actor.value
                row[ProductTable.publishedAt] shouldBe null
                val bare = db.transactions.read { ProductTable.selectAll().where { ProductTable.productId eq "P0002" }.single() }
                bare[ProductTable.description] shouldBe ""
                bare[ProductTable.imageUrl] shouldBe null
            }
        }

        test("분류가 없으면 CategoryNotFoundException 이고 아무것도 만들지 않는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                shouldThrow<CategoryNotFoundException> { db.handler().createProduct(command(categoryId = "C9999")) }

                db.count() shouldBe 0
            }
        }

        test("분류가 비활성이면 CategoryInactiveException 이고 아무것도 만들지 않는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.deactivate(LEAF)

                shouldThrow<CategoryInactiveException> { db.handler().createProduct(command()) }

                db.count() shouldBe 0
            }
        }

        test("대분류 · 중분류에 등록하려 하면 CategoryNotLeafException 이고 아무것도 만들지 않는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                shouldThrow<CategoryNotLeafException> { db.handler().createProduct(command(categoryId = TOP)) }
                shouldThrow<CategoryNotLeafException> { db.handler().createProduct(command(categoryId = MIDDLE)) }

                db.count() shouldBe 0
            }
        }

        test("분류가 비활성이면서 소분류가 아니면 CategoryInactiveException 이 먼저다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.deactivate(LEAF)
                db.deactivate(MIDDLE)

                shouldThrow<CategoryInactiveException> { db.handler().createProduct(command(categoryId = MIDDLE)) }
            }
        }

        test("같은 이름의 상품을 같은 분류에 또 등록할 수 있다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                val handler = db.handler()

                handler.createProduct(command())
                handler.createProduct(command())

                db.count() shouldBe 2
            }
        }

        test("분류를 비활성화하는 트랜잭션이 열려 있으면 등록은 그 커밋을 기다렸다가 CategoryInactiveException 으로 거절된다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                val categories = CategoryCommandPersistenceAdapter()
                val locked = CountDownLatch(1)
                val release = CountDownLatch(1)

                val deactivating =
                    CompletableFuture.runAsync {
                        db.transactions.write {
                            categories.findByIdForUpdate(CategoryId(LEAF))
                            CategoryTable.update({ CategoryTable.categoryId eq LEAF }) {
                                it[status] = CategoryStatus.INACTIVE
                                it[deactivatedAt] = now
                            }
                            locked.countDown()
                            release.await(10, TimeUnit.SECONDS) shouldBe true
                        }
                    }
                locked.await(10, TimeUnit.SECONDS) shouldBe true
                val creating = CompletableFuture.supplyAsync { runCatching { db.handler().createProduct(command()) } }
                Thread.sleep(500)

                creating.isDone shouldBe false
                release.countDown()
                deactivating.get(10, TimeUnit.SECONDS)
                creating.get(10, TimeUnit.SECONDS).exceptionOrNull().shouldBeInstanceOf<CategoryInactiveException>()

                db.count() shouldBe 0
            }
        }

        test("DRAFT 상품을 공개하면 PUBLISHED 가 되고 공개 · 고친 시각과 고친 행위자가 명령의 것이며, 등록한 시각 · 행위자는 그대로다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", publishedAt = null)

                val result = db.handler().publishProduct(publish())

                result shouldBe PublishProductResult(ProductId("P0001"), ProductStatus.PUBLISHED)
                val row = db.product()
                row[ProductTable.status] shouldBe ProductStatus.PUBLISHED
                row[ProductTable.publishedAt] shouldBe now
                row[ProductTable.updatedAt] shouldBe now
                row[ProductTable.updatedBy] shouldBe actor.value
                row[ProductTable.createdAt] shouldBe ProductFixtures.CREATED_AT
                row[ProductTable.createdBy] shouldBe CREATED_BY
            }
        }

        test("공개하면 outbox 에 product.published 가 한 줄 생긴다: 토픽 · key 는 productId · eventId 는 product-published:<productId> · 감사 값 없는 페이로드") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", name = "흰 머그컵", price = 12_000, imageUrl = "/images/mug.webp", publishedAt = null)

                db.handler().publishProduct(publish())

                val row = db.outbox().single()
                row[OutboxTable.topic] shouldBe "commerce.catalog.product.published.v1"
                row[OutboxTable.msgKey] shouldBe "P0001"
                row[OutboxTable.sentAt] shouldBe null
                ContractJson.readEnvelope<ProductPublishedV1>(row[OutboxTable.payload]) shouldBe
                    EventEnvelope(
                        eventId = "product-published:P0001",
                        eventType = "commerce.catalog.product.published",
                        schemaVersion = 1,
                        occurredAt = now,
                        producer = "catalog-service",
                        payload =
                            ProductPublishedV1(
                                productId = ProductId("P0001"),
                                name = "흰 머그컵",
                                price = Money(12_000),
                                imageUrl = ImageUrl("/images/mug.webp"),
                                categoryId = CategoryId(LEAF),
                                publishedAt = now,
                            ),
                    )
                val payload = ContractJson.mapper.readTree(row[OutboxTable.payload]).get("payload")
                payload.propertyNames().toSet() shouldBe setOf("productId", "name", "price", "imageUrl", "categoryId", "publishedAt")
            }
        }

        test("대표 이미지가 없는 상품을 공개하면 페이로드의 imageUrl 은 null 이다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", publishedAt = null)

                db.handler().publishProduct(publish())

                val payload = ContractJson.mapper.readTree(db.outbox().single()[OutboxTable.payload]).get("payload")
                payload.get("imageUrl").isNull shouldBe true
            }
        }

        test("없는 상품을 공개하려 하면 ProductNotFoundException 이고 outbox 에 아무것도 쓰지 않는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                shouldThrow<ProductNotFoundException> { db.handler().publishProduct(publish("P9999")) }

                db.outbox().size shouldBe 0
            }
        }

        test("분류가 비활성이면 공개는 CategoryInactiveException 이고 상품은 DRAFT 그대로이며 outbox 에 아무것도 쓰지 않는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", publishedAt = null)
                db.deactivate(LEAF)

                shouldThrow<CategoryInactiveException> { db.handler().publishProduct(publish()) }

                val row = db.product()
                row[ProductTable.status] shouldBe ProductStatus.DRAFT
                row[ProductTable.publishedAt] shouldBe null
                row[ProductTable.updatedAt] shouldBe ProductFixtures.CREATED_AT
                row[ProductTable.updatedBy] shouldBe CREATED_BY
                db.outbox().size shouldBe 0
            }
        }

        test("이미 공개된 상품을 다시 공개하면 PUBLISHED 를 그대로 돌려주고 공개 시각 · 감사 컬럼이 바뀌지 않으며 outbox 행이 늘지 않는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", publishedAt = null)
                val handler = db.handler()
                handler.publishProduct(publish())
                val other = UserId("33333333-3333-4333-8333-333333333333")
                val later =
                    ProductCommandHandler(
                        db.transactions,
                        CategoryCommandPersistenceAdapter(),
                        ProductCommandPersistenceAdapter(),
                        ProductMessageAdapter(OutboxAppender()),
                        Clock.fixed(now.plusSeconds(60), ZoneOffset.UTC),
                    )

                val result = later.publishProduct(publish(actorId = other))

                result shouldBe PublishProductResult(ProductId("P0001"), ProductStatus.PUBLISHED)
                val row = db.product()
                row[ProductTable.publishedAt] shouldBe now
                row[ProductTable.updatedAt] shouldBe now
                row[ProductTable.updatedBy] shouldBe actor.value
                db.outbox().size shouldBe 1
            }
        }

        test("공개된 뒤 분류가 비활성이 된 상품을 다시 공개해도 거절하지 않고 PUBLISHED 를 그대로 돌려준다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001")
                db.deactivate(LEAF)

                db.handler().publishProduct(publish()).status shouldBe ProductStatus.PUBLISHED

                db.product()[ProductTable.publishedAt] shouldBe PUBLISHED_AT
                db.outbox().size shouldBe 0
            }
        }

        test("같은 상품의 공개 둘이 동시에 오면 둘 다 PUBLISHED 를 받고 outbox 행은 하나다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", publishedAt = null)
                val handler = db.handler()

                val start = CountDownLatch(1)
                val publishing =
                    (1..2).map {
                        CompletableFuture.supplyAsync {
                            start.await(10, TimeUnit.SECONDS)
                            handler.publishProduct(publish())
                        }
                    }
                start.countDown()
                val results = publishing.map { it.get(10, TimeUnit.SECONDS) }

                results.map { it.status } shouldBe listOf(ProductStatus.PUBLISHED, ProductStatus.PUBLISHED)
                db.outbox().size shouldBe 1
            }
        }

        test("outbox 에 쓰지 못하면 상품 상태도 바뀌지 않는다 (한 트랜잭션)") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", publishedAt = null)
                val failing =
                    ProductCommandHandler(
                        db.transactions,
                        CategoryCommandPersistenceAdapter(),
                        ProductCommandPersistenceAdapter(),
                        object : ProductMessagePort {
                            override fun productPublished(product: ProductModel): Unit = error("outbox 에 쓰지 못했다")
                        },
                        Clock.fixed(now, ZoneOffset.UTC),
                    )

                shouldThrow<IllegalStateException> { failing.publishProduct(publish()) }

                val row = db.product()
                row[ProductTable.status] shouldBe ProductStatus.DRAFT
                row[ProductTable.publishedAt] shouldBe null
                row[ProductTable.updatedAt] shouldBe ProductFixtures.CREATED_AT
            }
        }

        test("분류를 비활성화하는 트랜잭션이 열려 있으면 공개는 그 커밋을 기다렸다가 CategoryInactiveException 으로 거절된다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.insertProduct("P0001", publishedAt = null)
                val categories = CategoryCommandPersistenceAdapter()
                val locked = CountDownLatch(1)
                val release = CountDownLatch(1)

                val deactivating =
                    CompletableFuture.runAsync {
                        db.transactions.write {
                            categories.findByIdForUpdate(CategoryId(LEAF))
                            CategoryTable.update({ CategoryTable.categoryId eq LEAF }) {
                                it[status] = CategoryStatus.INACTIVE
                                it[deactivatedAt] = now
                            }
                            locked.countDown()
                            release.await(10, TimeUnit.SECONDS) shouldBe true
                        }
                    }
                locked.await(10, TimeUnit.SECONDS) shouldBe true
                val publishing = CompletableFuture.supplyAsync { runCatching { db.handler().publishProduct(publish()) } }
                Thread.sleep(500)

                publishing.isDone shouldBe false
                release.countDown()
                deactivating.get(10, TimeUnit.SECONDS)
                publishing.get(10, TimeUnit.SECONDS).exceptionOrNull().shouldBeInstanceOf<CategoryInactiveException>()

                db.product()[ProductTable.status] shouldBe ProductStatus.DRAFT
                db.outbox().size shouldBe 0
            }
        }
    })
