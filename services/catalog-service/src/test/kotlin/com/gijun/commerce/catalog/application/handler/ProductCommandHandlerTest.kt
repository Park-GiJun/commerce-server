package com.gijun.commerce.catalog.application.handler

import com.gijun.commerce.catalog.application.dto.command.CreateProductCommand
import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.category.exception.CategoryInactiveException
import com.gijun.commerce.catalog.domain.category.exception.CategoryNotFoundException
import com.gijun.commerce.catalog.domain.category.exception.CategoryNotLeafException
import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.domain.product.vo.ProductDescription
import com.gijun.commerce.catalog.domain.product.vo.ProductName
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryCommandPersistenceAdapter
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.CREATED_AT
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.LEAF
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.MIDDLE
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.TOP
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.seedTree
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryTable
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product.ProductCommandPersistenceAdapter
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product.ProductTable
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import java.time.Clock
import java.time.ZoneOffset
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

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
                Clock.fixed(now, ZoneOffset.UTC),
            )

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

        suspend fun TestDatabase.count(): Long = transactions.read { ProductTable.selectAll().count() }

        suspend fun TestDatabase.deactivate(categoryId: String) {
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
                val locked = CompletableDeferred<Unit>()
                val release = CompletableDeferred<Unit>()

                coroutineScope {
                    val deactivating =
                        async {
                            db.transactions.write {
                                categories.findByIdForUpdate(CategoryId(LEAF))
                                CategoryTable.update({ CategoryTable.categoryId eq LEAF }) {
                                    it[status] = CategoryStatus.INACTIVE
                                    it[deactivatedAt] = now
                                }
                                locked.complete(Unit)
                                release.await()
                            }
                        }
                    locked.await()
                    val creating = async { runCatching { db.handler().createProduct(command()) } }
                    delay(500)

                    creating.isCompleted shouldBe false
                    release.complete(Unit)
                    deactivating.await()
                    creating.await().exceptionOrNull().shouldBeInstanceOf<CategoryInactiveException>()
                }

                db.count() shouldBe 0
            }
        }
    })
