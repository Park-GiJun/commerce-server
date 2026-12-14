package com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product

import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.domain.product.vo.ProductDescription
import com.gijun.commerce.catalog.domain.product.vo.ProductName
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.CREATED_BY
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.LEAF
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.MIDDLE
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.TOP
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.seedTree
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
import java.time.Instant
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.statements.InsertStatement
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

private object RawProductTable : Table("product") {
    val productId = varchar("product_id", 10)
    val status = varchar("status", 16)
}

@DisplayName("상품 표")
class ProductTableTest :
    FunSpec({
        val createdAt = Instant.parse("2026-12-04T01:00:00Z")
        val publishedAt = Instant.parse("2026-12-04T02:00:00Z")
        val editor = "22222222-2222-4222-8222-222222222222"

        fun ProductTable.draft(
            statement: InsertStatement<*>,
            productId: String = "P0001",
            price: Long = 12_000,
            categoryId: String = LEAF,
            categoryDepth: Short = 3,
        ) {
            statement[this.productId] = productId
            statement[this.categoryId] = categoryId
            statement[this.categoryDepth] = categoryDepth
            statement[name] = "머그컵"
            statement[description] = "350ml 세라믹"
            statement[this.price] = price
            statement[status] = ProductStatus.DRAFT
            statement[this.createdAt] = createdAt
            statement[createdBy] = CREATED_BY
            statement[updatedAt] = createdAt
            statement[updatedBy] = CREATED_BY
        }

        suspend fun TestDatabase.find(productId: String): ResultRow =
            transactions.read { ProductTable.selectAll().where { ProductTable.productId eq productId }.single() }

        test("넣은 DRAFT 상품을 읽으면 값이 그대로이고 공개 시각이 없다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.transactions.write { ProductTable.insert { draft(it) } }

                val row = db.find("P0001")

                row[ProductTable.productId] shouldBe "P0001"
                row[ProductTable.categoryId] shouldBe LEAF
                row[ProductTable.categoryDepth] shouldBe 3.toShort()
                row[ProductTable.name] shouldBe "머그컵"
                row[ProductTable.description] shouldBe "350ml 세라믹"
                row[ProductTable.price] shouldBe 12_000L
                row[ProductTable.status] shouldBe ProductStatus.DRAFT
                row[ProductTable.createdAt] shouldBe createdAt
                row[ProductTable.createdBy] shouldBe CREATED_BY
                row[ProductTable.updatedAt] shouldBe createdAt
                row[ProductTable.updatedBy] shouldBe CREATED_BY
                row[ProductTable.publishedAt] shouldBe null
            }
        }

        test("공개하면 상태와 공개 시각이 함께 바뀐다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.transactions.write { ProductTable.insert { draft(it) } }

                db.transactions.write {
                    ProductTable.update({ ProductTable.productId eq "P0001" }) {
                        it[status] = ProductStatus.PUBLISHED
                        it[ProductTable.publishedAt] = publishedAt
                    }
                } shouldBe 1

                val row = db.find("P0001")
                row[ProductTable.status] shouldBe ProductStatus.PUBLISHED
                row[ProductTable.publishedAt] shouldBe publishedAt
            }
        }

        test("고친 시각 · 행위자를 바꿔도 등록 시각 · 행위자는 그대로다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.transactions.write { ProductTable.insert { draft(it) } }

                db.transactions.write {
                    ProductTable.update({ ProductTable.productId eq "P0001" }) {
                        it[updatedAt] = publishedAt
                        it[updatedBy] = editor
                    }
                } shouldBe 1

                val row = db.find("P0001")
                row[ProductTable.createdAt] shouldBe createdAt
                row[ProductTable.createdBy] shouldBe CREATED_BY
                row[ProductTable.updatedAt] shouldBe publishedAt
                row[ProductTable.updatedBy] shouldBe editor
            }
        }

        test("고친 시각이 등록 시각보다 이르면 chk_product_updated_order 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.violationOf {
                    ProductTable.insert {
                        draft(it)
                        it[updatedAt] = createdAt.minusSeconds(1)
                    }
                } shouldBe "chk_product_updated_order"
                db.transactions.write { ProductTable.insert { draft(it) } }
                db.violationOf {
                    ProductTable.update({ ProductTable.productId eq "P0001" }) { it[updatedAt] = createdAt.minusSeconds(1) }
                } shouldBe "chk_product_updated_order"
            }
        }

        test("같은 상품 번호는 pk_product 로 한 번만 들어간다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.transactions.write { ProductTable.insert { draft(it) } }

                db.violationOf { ProductTable.insert { draft(it) } } shouldBe "pk_product"
            }
        }

        test("P 와 네 자리 이상 숫자가 아닌 상품 번호는 chk_product_product_id 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                listOf("P001", "p0001", "X0001", "P00A1").forEach { id ->
                    db.violationOf { ProductTable.insert { draft(it, productId = id) } } shouldBe "chk_product_product_id"
                }
            }
        }

        test("가격이 0 이하면 chk_product_price 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                listOf(0L, -1L).forEach { price ->
                    db.violationOf { ProductTable.insert { draft(it, price = price) } } shouldBe "chk_product_price"
                }
            }
        }

        test("이름이 비어 있으면 chk_product_name 으로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.violationOf {
                    ProductTable.insert {
                        draft(it)
                        it[name] = "  "
                    }
                } shouldBe "chk_product_name"
            }
        }

        test("이름 앞뒤에 공백이 있으면 chk_product_name_trimmed 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                listOf(" 머그컵", "머그컵 ", "\t머그컵", "머그컵\n", "머그컵\r\n").forEach { value ->
                    db.violationOf {
                        ProductTable.insert {
                            draft(it)
                            it[name] = value
                        }
                    } shouldBe "chk_product_name_trimmed"
                }
            }
        }

        test("이름 가운데의 공백은 받는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.violationOf {
                    ProductTable.insert {
                        draft(it)
                        it[name] = "세라믹 머그컵"
                    }
                } shouldBe null
            }
        }

        test("이름이 100자면 받는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                val longest = "가".repeat(100)

                db.violationOf {
                    ProductTable.insert {
                        draft(it)
                        it[name] = longest
                    }
                } shouldBe null
                db.find("P0001")[ProductTable.name] shouldBe longest
            }
        }

        test("이름이 100자를 넘으면 받지 않는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                shouldThrow<Exception> {
                    db.violationOf {
                        ProductTable.insert {
                            draft(it)
                            it[name] = "가".repeat(101)
                        }
                    }
                }
                db.transactions.read { ProductTable.selectAll().count() } shouldBe 0L
            }
        }

        test("설명은 비어 있을 수 있고 1,000자까지 들어간다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                val longest = "가".repeat(1_000)

                db.violationOf {
                    ProductTable.insert {
                        draft(it)
                        it[description] = ""
                    }
                    ProductTable.insert {
                        draft(it, productId = "P0002")
                        it[description] = longest
                    }
                } shouldBe null
                db.find("P0001")[ProductTable.description] shouldBe ""
                db.find("P0002")[ProductTable.description] shouldBe longest
            }
        }

        test("설명이 1,000자를 넘으면 chk_product_description_length 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.violationOf {
                    ProductTable.insert {
                        draft(it)
                        it[description] = "가".repeat(1_001)
                    }
                } shouldBe "chk_product_description_length"
            }
        }

        test("공개 시각 없이 PUBLISHED 로 바꾸면 chk_product_published_at 으로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.transactions.write { ProductTable.insert { draft(it) } }

                db.violationOf {
                    ProductTable.update({ ProductTable.productId eq "P0001" }) { it[status] = ProductStatus.PUBLISHED }
                } shouldBe "chk_product_published_at"
            }
        }

        test("DRAFT 에 공개 시각이 있으면 chk_product_published_at 으로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.transactions.write { ProductTable.insert { draft(it) } }

                db.violationOf {
                    ProductTable.update({ ProductTable.productId eq "P0001" }) { it[ProductTable.publishedAt] = publishedAt }
                } shouldBe "chk_product_published_at"
            }
        }

        test("공개 시각이 등록 시각보다 이르면 chk_product_published_order 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.transactions.write { ProductTable.insert { draft(it) } }

                db.violationOf {
                    ProductTable.update({ ProductTable.productId eq "P0001" }) {
                        it[status] = ProductStatus.PUBLISHED
                        it[ProductTable.publishedAt] = createdAt.minusSeconds(1)
                    }
                } shouldBe "chk_product_published_order"
            }
        }

        test("목록에 없는 상태 문자열은 chk_product_status 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.transactions.write { ProductTable.insert { draft(it) } }

                db.violationOf {
                    RawProductTable.update({ RawProductTable.productId eq "P0001" }) { it[RawProductTable.status] = "HIDDEN" }
                } shouldBe "chk_product_status"
            }
        }

        test("소분류가 아닌 분류에 붙이면 fk_product_category 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                listOf(TOP, MIDDLE).forEach { id ->
                    db.violationOf { ProductTable.insert { draft(it, categoryId = id) } } shouldBe "fk_product_category"
                }
            }
        }

        test("분류 깊이를 3 이 아니게 적으면 chk_product_category_depth 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.violationOf { ProductTable.insert { draft(it, categoryId = TOP, categoryDepth = 1) } } shouldBe
                    "chk_product_category_depth"
                db.violationOf { ProductTable.insert { draft(it, categoryId = MIDDLE, categoryDepth = 2) } } shouldBe
                    "chk_product_category_depth"
            }
        }

        test("없는 분류에 붙이면 fk_product_category 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.violationOf { ProductTable.insert { draft(it, categoryId = "C9999") } } shouldBe "fk_product_category"
            }
        }

        test("대표 이미지는 없을 수 있고, 넣은 주소는 그대로 읽힌다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.transactions.write {
                    ProductTable.insert { draft(it) }
                    ProductTable.insert {
                        draft(it, productId = "P0002")
                        it[imageUrl] = "/images/products/mug.webp"
                    }
                }

                db.find("P0001")[ProductTable.imageUrl] shouldBe null
                db.find("P0002")[ProductTable.imageUrl] shouldBe "/images/products/mug.webp"
            }
        }

        test("대표 이미지 주소는 2,048자까지 들어간다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                val longest = "/" + "a".repeat(2_047)

                db.violationOf {
                    ProductTable.insert {
                        draft(it)
                        it[imageUrl] = longest
                    }
                } shouldBe null
                db.find("P0001")[ProductTable.imageUrl] shouldBe longest
            }
        }

        test("빈 대표 이미지 주소는 chk_product_image_url 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.violationOf {
                    ProductTable.insert {
                        draft(it)
                        it[imageUrl] = ""
                    }
                } shouldBe "chk_product_image_url"
            }
        }

        test("읽은 행을 모델로 바꾼다: DRAFT 는 공개 시각이 없고 PUBLISHED 는 있다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.transactions.write {
                    ProductTable.insert {
                        draft(it)
                        it[imageUrl] = "https://cdn.example.com/mug.webp"
                    }
                }

                val draft = ProductTable.toModel(db.find("P0001"))
                draft.productId shouldBe ProductId("P0001")
                draft.categoryId shouldBe CategoryId(LEAF)
                draft.name shouldBe ProductName("머그컵")
                draft.description shouldBe ProductDescription("350ml 세라믹")
                draft.price shouldBe Money(12_000)
                draft.imageUrl shouldBe ImageUrl("https://cdn.example.com/mug.webp")
                draft.status shouldBe ProductStatus.DRAFT
                draft.createdAt shouldBe createdAt
                draft.createdBy shouldBe UserId(CREATED_BY)
                draft.updatedAt shouldBe createdAt
                draft.updatedBy shouldBe UserId(CREATED_BY)
                draft.publishedAt shouldBe null
                draft.isPublished shouldBe false

                db.transactions.write {
                    ProductTable.update({ ProductTable.productId eq "P0001" }) {
                        it[status] = ProductStatus.PUBLISHED
                        it[ProductTable.publishedAt] = publishedAt
                        it[updatedAt] = publishedAt
                        it[updatedBy] = editor
                    }
                }
                val published = ProductTable.toModel(db.find("P0001"))
                published.createdBy shouldBe UserId(CREATED_BY)
                published.updatedAt shouldBe publishedAt
                published.updatedBy shouldBe UserId(editor)
                published.status shouldBe ProductStatus.PUBLISHED
                published.publishedAt shouldBe publishedAt
                published.isPublished shouldBe true
            }
        }
    })
