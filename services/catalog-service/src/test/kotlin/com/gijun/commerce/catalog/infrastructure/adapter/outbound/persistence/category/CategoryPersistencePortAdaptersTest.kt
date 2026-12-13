package com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category

import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.category.exception.CategoryNameDuplicatedException
import com.gijun.commerce.catalog.domain.category.model.CategoryModel
import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.CREATED_AT
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.CREATED_BY
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.LEAF
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.MIDDLE
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.TOP
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.active
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.seedTree
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.update

@DisplayName("분류 영속성 어댑터")
class CategoryPersistencePortAdaptersTest :
    FunSpec({
        val adapter = CategoryQueryPersistenceAdapter()
        val commandAdapter = CategoryCommandPersistenceAdapter()
        val actor = UserId("22222222-2222-4222-8222-222222222222")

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
                leaf?.createdBy shouldBe UserId(CREATED_BY)
                leaf?.updatedAt shouldBe CREATED_AT
                leaf?.updatedBy shouldBe UserId(CREATED_BY)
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
                        active(it, "C0010", 1, null, "가전", createdAt = CREATED_AT.plusSeconds(5))
                    }
                    CategoryTable.insert { active(it, "C0004", 3, MIDDLE, "접시") }
                    CategoryTable.insert {
                        active(it, "C0005", 1, null, "가구", createdAt = CREATED_AT.minusSeconds(5))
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

        test("분류 번호는 시퀀스에서 받아 C 와 네 자리 이상 숫자로 매긴다") {
            TestDatabase.migrated("catalog").use { db ->
                db.transactions.write { listOf(commandAdapter.nextCategoryId(), commandAdapter.nextCategoryId()) } shouldContainExactly
                    listOf(CategoryId("C0001"), CategoryId("C0002"))
            }
        }

        test("잠그며 읽을 때는 비활성 분류도 읽고, 없는 분류는 null 이다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.deactivate(LEAF)

                val leaf = db.transactions.write { commandAdapter.findByIdForShare(CategoryId(LEAF)) }

                leaf?.status shouldBe CategoryStatus.INACTIVE
                leaf?.deactivatedAt shouldBe CREATED_AT.plusSeconds(10)
                db.transactions.write { commandAdapter.findByIdForShare(CategoryId(MIDDLE)) }?.parentId shouldBe CategoryId(TOP)
                db.transactions.write { commandAdapter.findByIdForShare(CategoryId("C9999")) } shouldBe null
            }
        }

        test("넣은 분류를 읽으면 모델이 그대로다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                val middle = db.transactions.read { adapter.findActiveById(CategoryId(MIDDLE)) }
                val plate = CategoryModel.create(CategoryId("C0004"), middle, CategoryName("접시"), CREATED_AT, actor)

                db.transactions.write { commandAdapter.insert(plate) }

                db.transactions.read { adapter.findActiveById(CategoryId("C0004")) } shouldBe plate
            }
        }

        test("같은 상위 분류 아래나 대분류끼리 이름이 겹치면 CategoryNameDuplicatedException 이다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                val top = db.transactions.read { adapter.findActiveById(CategoryId(TOP)) }
                val sibling = CategoryModel.create(CategoryId("C0004"), top, CategoryName("식기"), CREATED_AT, actor)
                val root = CategoryModel.create(CategoryId("C0005"), null, CategoryName("주방"), CREATED_AT, actor)

                shouldThrow<CategoryNameDuplicatedException> { db.transactions.write { commandAdapter.insert(sibling) } }
                shouldThrow<CategoryNameDuplicatedException> { db.transactions.write { commandAdapter.insert(root) } }
            }
        }

        test("이름 밖의 제약 위반은 그대로 올린다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                val sameId = CategoryModel.create(CategoryId(TOP), null, CategoryName("가전"), CREATED_AT, actor)

                db.violationOf { commandAdapter.insert(sameId) } shouldBe "pk_category"
            }
        }

        test("고치려고 잠그며 읽을 때도 비활성 분류를 읽고, 없는 분류는 null 이다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.deactivate(LEAF)

                db.transactions.write { commandAdapter.findByIdForUpdate(CategoryId(LEAF)) }?.status shouldBe CategoryStatus.INACTIVE
                db.transactions.write { commandAdapter.findByIdForUpdate(CategoryId(MIDDLE)) }?.name shouldBe CategoryName("식기")
                db.transactions.write { commandAdapter.findByIdForUpdate(CategoryId("C9999")) } shouldBe null
            }
        }

        test("아래에 활성 분류가 있는지는 바로 아래의 활성 분류만 본다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.transactions.read { commandAdapter.existsActiveChild(CategoryId(MIDDLE)) } shouldBe true
                db.transactions.read { commandAdapter.existsActiveChild(CategoryId(LEAF)) } shouldBe false

                db.deactivate(LEAF)

                db.transactions.read { commandAdapter.existsActiveChild(CategoryId(MIDDLE)) } shouldBe false
                db.transactions.read { commandAdapter.existsActiveChild(CategoryId(TOP)) } shouldBe true
            }
        }

        test("고친 분류를 읽으면 이름 · 상태 · 비활성 시각과 고친 시각 · 행위자가 모델대로이고 만든 시각 · 행위자는 그대로다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                val leaf = db.transactions.write { commandAdapter.findByIdForUpdate(CategoryId(LEAF)) }!!
                val changed =
                    leaf
                        .rename(CategoryName("찻잔"), CREATED_AT.plusSeconds(20), actor)
                        .deactivate(false, CREATED_AT.plusSeconds(30), actor)

                db.transactions.write { commandAdapter.update(changed) }

                val found = db.transactions.write { commandAdapter.findByIdForUpdate(CategoryId(LEAF)) }
                found shouldBe changed
                found?.createdAt shouldBe CREATED_AT
                found?.createdBy shouldBe UserId(CREATED_BY)
                found?.updatedAt shouldBe CREATED_AT.plusSeconds(30)
                found?.updatedBy shouldBe actor
            }
        }

        test("고친 이름이 같은 상위 분류 아래의 다른 분류와 겹치면 CategoryNameDuplicatedException 이다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                val middle = db.transactions.read { adapter.findActiveById(CategoryId(MIDDLE)) }
                val plate = CategoryModel.create(CategoryId("C0004"), middle, CategoryName("접시"), CREATED_AT, actor)
                db.transactions.write { commandAdapter.insert(plate) }

                shouldThrow<CategoryNameDuplicatedException> {
                    db.transactions.write { commandAdapter.update(plate.rename(CategoryName("머그컵"), CREATED_AT.plusSeconds(1), actor)) }
                }
            }
        }
    })
