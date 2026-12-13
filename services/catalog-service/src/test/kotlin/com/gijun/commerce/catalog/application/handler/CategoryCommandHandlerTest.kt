package com.gijun.commerce.catalog.application.handler

import com.gijun.commerce.catalog.application.dto.command.CreateCategoryCommand
import com.gijun.commerce.catalog.application.dto.command.DeactivateCategoryCommand
import com.gijun.commerce.catalog.application.dto.command.RenameCategoryCommand
import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.category.exception.CategoryDepthExceededException
import com.gijun.commerce.catalog.domain.category.exception.CategoryHasActiveChildrenException
import com.gijun.commerce.catalog.domain.category.exception.CategoryInactiveException
import com.gijun.commerce.catalog.domain.category.exception.CategoryNameDuplicatedException
import com.gijun.commerce.catalog.domain.category.exception.CategoryNotFoundException
import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryCommandPersistenceAdapter
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.CREATED_AT
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.CREATED_BY
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.LEAF
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.MIDDLE
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.TOP
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.seedTree
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryTable
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Clock
import java.time.ZoneOffset
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

@DisplayName("분류 명령 핸들러")
class CategoryCommandHandlerTest :
    FunSpec({
        val now = CREATED_AT.plusSeconds(60)
        val actor = UserId("22222222-2222-4222-8222-222222222222")
        val other = UserId("33333333-3333-4333-8333-333333333333")

        fun TestDatabase.handler() =
            CategoryCommandHandler(transactions, CategoryCommandPersistenceAdapter(), Clock.fixed(now, ZoneOffset.UTC))

        fun command(
            parentId: String?,
            name: String,
        ) = CreateCategoryCommand(parentId?.let(::CategoryId), CategoryName(name), actor)

        fun rename(
            categoryId: String,
            name: String,
        ) = RenameCategoryCommand(CategoryId(categoryId), CategoryName(name), actor)

        suspend fun TestDatabase.find(categoryId: CategoryId): ResultRow =
            transactions.read { CategoryTable.selectAll().where { CategoryTable.categoryId eq categoryId.value }.single() }

        suspend fun TestDatabase.count(): Long = transactions.read { CategoryTable.selectAll().count() }

        suspend fun TestDatabase.seedTreeAndSequence() {
            seedTree()
            transactions.write { repeat(3) { CategoryCommandPersistenceAdapter().nextCategoryId() } }
        }

        suspend fun TestDatabase.deactivate(categoryId: String) {
            transactions.write {
                CategoryTable.update({ CategoryTable.categoryId eq categoryId }) {
                    it[status] = CategoryStatus.INACTIVE
                    it[deactivatedAt] = now
                }
            }
        }

        test("상위 분류 없이 만들면 대분류이고, 그 아래로 중분류 · 소분류를 차례로 만든다. 만든 · 고친 시각과 행위자는 명령의 것이다") {
            TestDatabase.migrated("catalog").use { db ->
                val handler = db.handler()

                val top = handler.createCategory(command(null, "주방")).categoryId
                val middle = handler.createCategory(command(top.value, "식기")).categoryId
                val leaf = handler.createCategory(command(middle.value, "머그컵")).categoryId

                listOf(top, middle, leaf) shouldBe listOf(CategoryId("C0001"), CategoryId("C0002"), CategoryId("C0003"))
                val topRow = db.find(top)
                topRow[CategoryTable.parentId] shouldBe null
                topRow[CategoryTable.parentDepth] shouldBe null
                topRow[CategoryTable.depth] shouldBe 1.toShort()
                topRow[CategoryTable.name] shouldBe "주방"
                topRow[CategoryTable.status] shouldBe CategoryStatus.ACTIVE
                topRow[CategoryTable.createdAt] shouldBe now
                topRow[CategoryTable.createdBy] shouldBe actor.value
                topRow[CategoryTable.updatedAt] shouldBe now
                topRow[CategoryTable.updatedBy] shouldBe actor.value
                topRow[CategoryTable.deactivatedAt] shouldBe null
                val middleRow = db.find(middle)
                middleRow[CategoryTable.parentId] shouldBe top.value
                middleRow[CategoryTable.depth] shouldBe 2.toShort()
                val leafRow = db.find(leaf)
                leafRow[CategoryTable.parentId] shouldBe middle.value
                leafRow[CategoryTable.parentDepth] shouldBe 2.toShort()
                leafRow[CategoryTable.depth] shouldBe 3.toShort()
                leafRow[CategoryTable.createdBy] shouldBe actor.value
                leafRow[CategoryTable.updatedBy] shouldBe actor.value
            }
        }

        test("상위 분류가 없으면 CategoryNotFoundException 이고 아무것도 만들지 않는다") {
            TestDatabase.migrated("catalog").use { db ->
                shouldThrow<CategoryNotFoundException> { db.handler().createCategory(command("C9999", "식기")) }

                db.count() shouldBe 0
            }
        }

        test("상위 분류가 비활성이면 CategoryInactiveException 이다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTreeAndSequence()
                db.deactivate(LEAF)
                db.deactivate(MIDDLE)

                shouldThrow<CategoryInactiveException> { db.handler().createCategory(command(MIDDLE, "접시")) }

                db.count() shouldBe 3
            }
        }

        test("소분류 아래에 만들려 하면 CategoryDepthExceededException 이다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTreeAndSequence()

                shouldThrow<CategoryDepthExceededException> { db.handler().createCategory(command(LEAF, "손잡이 머그컵")) }

                db.count() shouldBe 3
            }
        }

        test("같은 상위 분류 아래에 같은 이름이 있으면 CategoryNameDuplicatedException 이다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTreeAndSequence()

                shouldThrow<CategoryNameDuplicatedException> { db.handler().createCategory(command(TOP, "식기")) }

                db.count() shouldBe 3
            }
        }

        test("대분류끼리 이름이 겹쳐도 CategoryNameDuplicatedException 이다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTreeAndSequence()

                shouldThrow<CategoryNameDuplicatedException> { db.handler().createCategory(command(null, "주방")) }
            }
        }

        test("비활성 분류도 이름을 차지한다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTreeAndSequence()
                db.deactivate(LEAF)

                shouldThrow<CategoryNameDuplicatedException> { db.handler().createCategory(command(MIDDLE, "머그컵")) }
            }
        }

        test("상위 분류가 다르면 같은 이름으로 만들 수 있다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTreeAndSequence()
                val handler = db.handler()

                val other = handler.createCategory(command(null, "생활")).categoryId
                val created = handler.createCategory(command(other.value, "식기")).categoryId

                db.find(created)[CategoryTable.parentId] shouldBe other.value
                db.count() shouldBe 5
            }
        }

        test("이름을 바꾸면 이름과 고친 시각 · 행위자만 바뀌고 만든 시각 · 행위자와 나머지 칸은 그대로다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.handler().renameCategory(rename(LEAF, "찻잔")).categoryId shouldBe CategoryId(LEAF)

                val row = db.find(CategoryId(LEAF))
                row[CategoryTable.name] shouldBe "찻잔"
                row[CategoryTable.parentId] shouldBe MIDDLE
                row[CategoryTable.status] shouldBe CategoryStatus.ACTIVE
                row[CategoryTable.createdAt] shouldBe CREATED_AT
                row[CategoryTable.createdBy] shouldBe CREATED_BY
                row[CategoryTable.updatedAt] shouldBe now
                row[CategoryTable.updatedBy] shouldBe actor.value
                row[CategoryTable.deactivatedAt] shouldBe null
            }
        }

        test("없는 분류의 이름을 바꾸려 하면 CategoryNotFoundException 이다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                shouldThrow<CategoryNotFoundException> { db.handler().renameCategory(rename("C9999", "찻잔")) }
            }
        }

        test("비활성 분류의 이름을 바꾸려 하면 CategoryInactiveException 이고 이름은 그대로다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.deactivate(LEAF)

                shouldThrow<CategoryInactiveException> { db.handler().renameCategory(rename(LEAF, "찻잔")) }

                db.find(CategoryId(LEAF))[CategoryTable.name] shouldBe "머그컵"
            }
        }

        test("같은 상위 분류 아래의 다른 분류와 이름이 겹치게 바꾸면 CategoryNameDuplicatedException 이고 이름과 감사 컬럼은 그대로다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTreeAndSequence()
                val handler = db.handler()
                handler.createCategory(command(MIDDLE, "접시"))

                shouldThrow<CategoryNameDuplicatedException> { handler.renameCategory(rename(LEAF, "접시")) }

                val row = db.find(CategoryId(LEAF))
                row[CategoryTable.name] shouldBe "머그컵"
                row[CategoryTable.updatedAt] shouldBe CREATED_AT
                row[CategoryTable.updatedBy] shouldBe CREATED_BY
            }
        }

        test("지금 이름과 같은 이름으로 바꾸는 것은 되고, 바뀐 것이 없어 감사 컬럼은 그대로다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.handler().renameCategory(rename(LEAF, "머그컵")).categoryId shouldBe CategoryId(LEAF)

                val row = db.find(CategoryId(LEAF))
                row[CategoryTable.name] shouldBe "머그컵"
                row[CategoryTable.updatedAt] shouldBe CREATED_AT
                row[CategoryTable.updatedBy] shouldBe CREATED_BY
            }
        }

        test("아래에 활성 분류가 없으면 비활성화되고, 비활성 시각과 고친 시각은 같은 시각이며 고친 행위자는 명령의 행위자다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                val result = db.handler().deactivateCategory(DeactivateCategoryCommand(CategoryId(LEAF), actor))

                result.status shouldBe CategoryStatus.INACTIVE
                val row = db.find(CategoryId(LEAF))
                row[CategoryTable.status] shouldBe CategoryStatus.INACTIVE
                row[CategoryTable.deactivatedAt] shouldBe now
                row[CategoryTable.updatedAt] shouldBe now
                row[CategoryTable.updatedBy] shouldBe actor.value
                row[CategoryTable.createdAt] shouldBe CREATED_AT
                row[CategoryTable.createdBy] shouldBe CREATED_BY
                row[CategoryTable.name] shouldBe "머그컵"
            }
        }

        test("아래에 활성 분류가 남아 있으면 CategoryHasActiveChildrenException 이고 상태는 그대로다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                shouldThrow<CategoryHasActiveChildrenException> {
                    db.handler().deactivateCategory(DeactivateCategoryCommand(CategoryId(MIDDLE), actor))
                }

                val row = db.find(CategoryId(MIDDLE))
                row[CategoryTable.status] shouldBe CategoryStatus.ACTIVE
                row[CategoryTable.updatedAt] shouldBe CREATED_AT
                row[CategoryTable.updatedBy] shouldBe CREATED_BY
            }
        }

        test("아래에서 위로 차례로 비활성화할 수 있다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                val handler = db.handler()

                listOf(LEAF, MIDDLE, TOP).forEach { handler.deactivateCategory(DeactivateCategoryCommand(CategoryId(it), actor)) }

                listOf(LEAF, MIDDLE, TOP).forEach { db.find(CategoryId(it))[CategoryTable.status] shouldBe CategoryStatus.INACTIVE }
            }
        }

        test("이미 비활성인 분류를 다시 비활성화하면 오류 없이 INACTIVE 이고 비활성 시각과 감사 컬럼은 처음 것 그대로다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                val first = CREATED_AT.plusSeconds(5)
                CategoryCommandHandler(db.transactions, CategoryCommandPersistenceAdapter(), Clock.fixed(first, ZoneOffset.UTC))
                    .deactivateCategory(DeactivateCategoryCommand(CategoryId(LEAF), other))

                val result = db.handler().deactivateCategory(DeactivateCategoryCommand(CategoryId(LEAF), actor))

                result.status shouldBe CategoryStatus.INACTIVE
                val row = db.find(CategoryId(LEAF))
                row[CategoryTable.deactivatedAt] shouldBe first
                row[CategoryTable.updatedAt] shouldBe first
                row[CategoryTable.updatedBy] shouldBe other.value
            }
        }

        test("없는 분류를 비활성화하려 하면 CategoryNotFoundException 이다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                shouldThrow<CategoryNotFoundException> {
                    db.handler().deactivateCategory(DeactivateCategoryCommand(CategoryId("C9999"), actor))
                }
            }
        }
    })
