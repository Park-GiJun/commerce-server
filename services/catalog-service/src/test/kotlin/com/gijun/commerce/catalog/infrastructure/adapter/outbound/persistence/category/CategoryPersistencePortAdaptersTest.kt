package com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category

import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.CREATED_AT
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.LEAF
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.MIDDLE
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.TOP
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.active
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.seedTree
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.update

class CategoryPersistencePortAdaptersTest :
    FunSpec({
        val adapter = CategoryQueryPersistenceAdapter()

        suspend fun TestDatabase.deactivate(categoryId: String) {
            transactions.write {
                CategoryTable.update({ CategoryTable.categoryId eq categoryId }) {
                    it[status] = CategoryStatus.INACTIVE
                    it[deactivatedAt] = CREATED_AT.plusSeconds(10)
                }
            }
        }

        test("활성 분류를 모델로 읽는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                val leaf = db.transactions.query { adapter.findActiveById(CategoryId(LEAF)) }

                leaf?.categoryId shouldBe CategoryId(LEAF)
                leaf?.parentId shouldBe CategoryId(MIDDLE)
                leaf?.depth shouldBe 3
                leaf?.name shouldBe CategoryName("머그컵")
                leaf?.status shouldBe CategoryStatus.ACTIVE
                leaf?.createdAt shouldBe CREATED_AT
                leaf?.deactivatedAt shouldBe null
                db.transactions.query { adapter.findActiveById(CategoryId(TOP)) }?.parentId shouldBe null
            }
        }

        test("없는 분류와 비활성 분류는 읽지 않는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.deactivate(LEAF)

                db.transactions.query { adapter.findActiveById(CategoryId(LEAF)) } shouldBe null
                db.transactions.query { adapter.findActiveById(CategoryId("C9999")) } shouldBe null
            }
        }

        test("활성 분류 전부를 만든 순서로 주고 비활성 분류는 뺀다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.transactions.write {
                    CategoryTable.insert {
                        active(it, "C0010", 1, null, "가전")
                        it[createdAt] = CREATED_AT.plusSeconds(5)
                    }
                    CategoryTable.insert { active(it, "C0004", 3, MIDDLE, "접시") }
                    CategoryTable.insert {
                        active(it, "C0005", 1, null, "가구")
                        it[createdAt] = CREATED_AT.minusSeconds(5)
                    }
                }
                db.deactivate("C0004")

                db.transactions.query { adapter.findAllActive() }.map { it.categoryId.value } shouldContainExactly
                    listOf("C0005", TOP, MIDDLE, LEAF, "C0010")
            }
        }

        test("분류가 없으면 빈 목록이다") {
            TestDatabase.migrated("catalog").use { db ->
                db.transactions.query { adapter.findAllActive() }.shouldBeEmpty()
            }
        }
    })
