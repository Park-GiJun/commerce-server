package com.gijun.commerce.catalog.domain.category

import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.category.exception.CategoryHasActiveChildrenException
import com.gijun.commerce.catalog.domain.category.exception.CategoryInactiveException
import com.gijun.commerce.catalog.domain.category.model.CategoryModel
import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.UserId
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import java.time.Instant

@DisplayName("분류 모델")
class CategoryModelTest :
    FunSpec({
        val createdAt = Instant.parse("2026-12-04T00:00:00Z")
        val later = createdAt.plusSeconds(60)
        val creator = UserId("11111111-1111-4111-8111-111111111111")
        val editor = UserId("22222222-2222-4222-8222-222222222222")

        fun root() = CategoryModel.create(CategoryId("C0001"), null, CategoryName("주방"), createdAt, creator)

        test("만들면 고친 시각 · 행위자가 만든 시각 · 행위자와 같다") {
            val parent = root()
            val child = CategoryModel.create(CategoryId("C0002"), parent, CategoryName("식기"), later, editor)

            parent.createdAt shouldBe createdAt
            parent.createdBy shouldBe creator
            parent.updatedAt shouldBe createdAt
            parent.updatedBy shouldBe creator
            child.depth shouldBe 2
            child.createdBy shouldBe editor
            child.updatedAt shouldBe later
            child.updatedBy shouldBe editor
        }

        test("이름을 바꾸면 고친 시각 · 행위자가 바뀌고 만든 시각 · 행위자는 그대로다") {
            val renamed = root().rename(CategoryName("생활"), later, editor)

            renamed shouldBe root().copy(name = CategoryName("생활"), updatedAt = later, updatedBy = editor)
        }

        test("지금 이름과 같은 이름으로 바꾸면 아무것도 바뀌지 않는다") {
            val category = root()

            category.rename(CategoryName("주방"), later, editor) shouldBeSameInstanceAs category
        }

        test("비활성 분류의 이름은 바꿀 수 없다") {
            val inactive = root().deactivate(hasActiveChildren = false, deactivatedAt = later, deactivatedBy = editor)

            shouldThrow<CategoryInactiveException> { inactive.rename(CategoryName("생활"), later.plusSeconds(1), creator) }
        }

        test("비활성화하면 비활성 시각과 고친 시각이 같고 고친 행위자는 비활성화한 행위자다") {
            val inactive = root().deactivate(hasActiveChildren = false, deactivatedAt = later, deactivatedBy = editor)

            inactive shouldBe
                root().copy(status = CategoryStatus.INACTIVE, updatedAt = later, updatedBy = editor, deactivatedAt = later)
        }

        test("이미 비활성인 분류를 비활성화하면 아무것도 바뀌지 않는다") {
            val inactive = root().deactivate(hasActiveChildren = false, deactivatedAt = later, deactivatedBy = editor)

            inactive.deactivate(
                hasActiveChildren = false,
                deactivatedAt = later.plusSeconds(60),
                deactivatedBy = creator,
            ) shouldBeSameInstanceAs
                inactive
        }

        test("아래에 활성 분류가 있으면 비활성화할 수 없다") {
            shouldThrow<CategoryHasActiveChildrenException> {
                root().deactivate(hasActiveChildren = true, deactivatedAt = later, deactivatedBy = editor)
            }
        }

        test("고친 시각이 만든 시각보다 이른 분류는 만들 수 없다") {
            shouldThrow<IllegalArgumentException> { root().copy(updatedAt = createdAt.minusSeconds(1)) }
        }
    })
