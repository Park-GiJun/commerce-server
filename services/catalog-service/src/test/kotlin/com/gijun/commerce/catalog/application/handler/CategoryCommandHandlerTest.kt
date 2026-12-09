package com.gijun.commerce.catalog.application.handler

import com.gijun.commerce.catalog.application.dto.command.CreateCategoryCommand
import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryCommandPersistenceAdapter
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.CREATED_AT
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.LEAF
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.MIDDLE
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.TOP
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures.seedTree
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryTable
import com.gijun.commerce.catalog.shared.domain.exception.CategoryDepthExceededException
import com.gijun.commerce.catalog.shared.domain.exception.CategoryInactiveException
import com.gijun.commerce.catalog.shared.domain.exception.CategoryNameDuplicatedException
import com.gijun.commerce.catalog.shared.domain.exception.CategoryNotFoundException
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Clock
import java.time.ZoneOffset
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

class CategoryCommandHandlerTest :
    FunSpec({
        val now = CREATED_AT.plusSeconds(60)

        fun TestDatabase.handler() =
            CategoryCommandHandler(transactions, CategoryCommandPersistenceAdapter(), Clock.fixed(now, ZoneOffset.UTC))

        fun command(
            parentId: String?,
            name: String,
        ) = CreateCategoryCommand(parentId?.let(::CategoryId), CategoryName(name))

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

        test("상위 분류 없이 만들면 대분류이고, 그 아래로 중분류 · 소분류를 차례로 만든다") {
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
                topRow[CategoryTable.deactivatedAt] shouldBe null
                val middleRow = db.find(middle)
                middleRow[CategoryTable.parentId] shouldBe top.value
                middleRow[CategoryTable.depth] shouldBe 2.toShort()
                val leafRow = db.find(leaf)
                leafRow[CategoryTable.parentId] shouldBe middle.value
                leafRow[CategoryTable.parentDepth] shouldBe 2.toShort()
                leafRow[CategoryTable.depth] shouldBe 3.toShort()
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
    })
