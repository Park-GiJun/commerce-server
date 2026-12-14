package com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category

import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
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
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

private object RawCategoryTable : Table("category") {
    val categoryId = varchar("category_id", 10)
    val status = varchar("status", 16)
}

@DisplayName("분류 표")
class CategoryTableTest :
    FunSpec({
        val deactivatedAt = CREATED_AT.plusSeconds(3_600)
        val editor = "22222222-2222-4222-8222-222222222222"

        suspend fun TestDatabase.find(categoryId: String): ResultRow =
            transactions.read { CategoryTable.selectAll().where { CategoryTable.categoryId eq categoryId }.single() }

        test("넣은 대 · 중 · 소분류를 읽으면 값이 그대로이고 상위 분류와 깊이가 짝을 이룬다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                val top = db.find(TOP)
                top[CategoryTable.parentId] shouldBe null
                top[CategoryTable.parentDepth] shouldBe null
                top[CategoryTable.depth] shouldBe 1.toShort()
                top[CategoryTable.name] shouldBe "주방"
                top[CategoryTable.status] shouldBe CategoryStatus.ACTIVE
                top[CategoryTable.createdAt] shouldBe CREATED_AT
                top[CategoryTable.createdBy] shouldBe CREATED_BY
                top[CategoryTable.updatedAt] shouldBe CREATED_AT
                top[CategoryTable.updatedBy] shouldBe CREATED_BY
                top[CategoryTable.deactivatedAt] shouldBe null

                val middle = db.find(MIDDLE)
                middle[CategoryTable.parentId] shouldBe TOP
                middle[CategoryTable.parentDepth] shouldBe 1.toShort()
                middle[CategoryTable.depth] shouldBe 2.toShort()

                val leaf = db.find(LEAF)
                leaf[CategoryTable.parentId] shouldBe MIDDLE
                leaf[CategoryTable.parentDepth] shouldBe 2.toShort()
                leaf[CategoryTable.depth] shouldBe 3.toShort()
                leaf[CategoryTable.name] shouldBe "머그컵"
            }
        }

        test("고친 시각 · 행위자를 바꿔도 만든 시각 · 행위자는 그대로다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.transactions.write {
                    CategoryTable.update({ CategoryTable.categoryId eq LEAF }) {
                        it[name] = "찻잔"
                        it[updatedAt] = deactivatedAt
                        it[updatedBy] = editor
                    }
                } shouldBe 1

                val row = db.find(LEAF)
                row[CategoryTable.createdAt] shouldBe CREATED_AT
                row[CategoryTable.createdBy] shouldBe CREATED_BY
                row[CategoryTable.updatedAt] shouldBe deactivatedAt
                row[CategoryTable.updatedBy] shouldBe editor
            }
        }

        test("고친 시각이 만든 시각보다 이르면 chk_category_updated_order 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.violationOf {
                    CategoryTable.insert {
                        active(it, "C0010", 1, null, "가전")
                        it[updatedAt] = CREATED_AT.minusSeconds(1)
                    }
                } shouldBe "chk_category_updated_order"
                db.violationOf {
                    CategoryTable.update({ CategoryTable.categoryId eq LEAF }) { it[updatedAt] = CREATED_AT.minusSeconds(1) }
                } shouldBe "chk_category_updated_order"
            }
        }

        test("읽은 행을 모델로 바꾸면 감사 값이 그대로다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.transactions.write {
                    CategoryTable.update({ CategoryTable.categoryId eq LEAF }) {
                        it[status] = CategoryStatus.INACTIVE
                        it[CategoryTable.deactivatedAt] = deactivatedAt
                        it[updatedAt] = deactivatedAt
                        it[updatedBy] = editor
                    }
                }

                val leaf = CategoryTable.toModel(db.find(LEAF))

                leaf.categoryId shouldBe CategoryId(LEAF)
                leaf.createdAt shouldBe CREATED_AT
                leaf.createdBy shouldBe UserId(CREATED_BY)
                leaf.updatedAt shouldBe deactivatedAt
                leaf.updatedBy shouldBe UserId(editor)
                leaf.deactivatedAt shouldBe deactivatedAt
                leaf.isActive shouldBe false
            }
        }

        test("같은 분류 번호는 pk_category 로 한 번만 들어간다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.violationOf { CategoryTable.insert { active(it, TOP, 1, null, "가전") } } shouldBe "pk_category"
            }
        }

        test("C 와 네 자리 이상 숫자가 아닌 분류 번호는 chk_category_category_id 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                listOf("C001", "c0001", "P0001", "C00A1").forEach { id ->
                    db.violationOf { CategoryTable.insert { active(it, id, 1, null, "주방") } } shouldBe "chk_category_category_id"
                }
            }
        }

        test("깊이가 1 ~ 3 밖이면 chk_category_depth 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.violationOf { CategoryTable.insert { active(it, "C0010", 0, null, "영") } } shouldBe "chk_category_depth"
                db.violationOf { CategoryTable.insert { active(it, "C0011", 4, LEAF, "넷") } } shouldBe "chk_category_depth"
            }
        }

        test("깊이와 상위 분류의 짝이 어긋나면 chk_category_parent 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.violationOf {
                    CategoryTable.insert { active(it, "C0010", 1, TOP, "상위가 있는 대분류", parentDepth = 1) }
                } shouldBe "chk_category_parent"
                db.violationOf {
                    CategoryTable.insert { active(it, "C0011", 2, null, "상위가 없는 중분류") }
                } shouldBe "chk_category_parent"
                db.violationOf {
                    CategoryTable.insert { active(it, "C0012", 2, TOP, "상위 깊이가 없는 중분류", parentDepth = null) }
                } shouldBe "chk_category_parent"
                db.violationOf {
                    CategoryTable.insert { active(it, "C0013", 3, TOP, "두 단계 위를 가리키는 소분류", parentDepth = 1) }
                } shouldBe "chk_category_parent"
            }
        }

        test("적은 상위 깊이가 상위 분류의 실제 깊이와 다르면 fk_category_parent 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.violationOf { CategoryTable.insert { active(it, "C0010", 3, TOP, "대분류 아래 소분류") } } shouldBe "fk_category_parent"
                db.violationOf { CategoryTable.insert { active(it, "C0011", 2, LEAF, "소분류 아래 중분류") } } shouldBe "fk_category_parent"
            }
        }

        test("없는 상위 분류를 가리키면 fk_category_parent 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.violationOf { CategoryTable.insert { active(it, "C0010", 2, "C9999", "고아") } } shouldBe "fk_category_parent"
            }
        }

        test("같은 상위 분류 아래 이름이 겹치면 uq_category_sibling_name 으로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.violationOf { CategoryTable.insert { active(it, "C0010", 2, TOP, "식기") } } shouldBe "uq_category_sibling_name"
            }
        }

        test("대분류끼리 이름이 겹치면 uq_category_root_name 으로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.violationOf { CategoryTable.insert { active(it, "C0010", 1, null, "주방") } } shouldBe "uq_category_root_name"
            }
        }

        test("상위 분류가 다르면 같은 이름을 쓸 수 있다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.violationOf {
                    CategoryTable.insert { active(it, "C0010", 1, null, "생활") }
                    CategoryTable.insert { active(it, "C0011", 2, "C0010", "식기") }
                    CategoryTable.insert { active(it, "C0012", 2, TOP, "주방") }
                } shouldBe null
            }
        }

        test("비활성 분류도 이름을 차지한다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()
                db.transactions.write {
                    CategoryTable.update({ CategoryTable.categoryId eq MIDDLE }) {
                        it[status] = CategoryStatus.INACTIVE
                        it[CategoryTable.deactivatedAt] = deactivatedAt
                    }
                }

                db.violationOf { CategoryTable.insert { active(it, "C0010", 2, TOP, "식기") } } shouldBe "uq_category_sibling_name"
            }
        }

        test("이름이 비어 있으면 chk_category_name 으로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.violationOf { CategoryTable.insert { active(it, TOP, 1, null, "  ") } } shouldBe "chk_category_name"
            }
        }

        test("이름 앞뒤에 공백이 있으면 chk_category_name_trimmed 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                listOf(" 의류", "의류 ", "\t의류", "의류\n", "의류\r\n").forEach { name ->
                    db.violationOf { CategoryTable.insert { active(it, TOP, 1, null, name) } } shouldBe "chk_category_name_trimmed"
                }
            }
        }

        test("이름 가운데의 공백은 받는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.violationOf { CategoryTable.insert { active(it, TOP, 1, null, "생활 용품") } } shouldBe null
            }
        }

        test("이름이 30자면 받는다") {
            TestDatabase.migrated("catalog").use { db ->
                val longest = "가".repeat(30)

                db.violationOf { CategoryTable.insert { active(it, TOP, 1, null, longest) } } shouldBe null
                db.find(TOP)[CategoryTable.name] shouldBe longest
            }
        }

        test("이름이 30자를 넘으면 chk_category_name_length 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                listOf(31, 50).forEach { length ->
                    db.violationOf { CategoryTable.insert { active(it, TOP, 1, null, "가".repeat(length)) } } shouldBe
                        "chk_category_name_length"
                }
            }
        }

        test("비활성화하면 상태와 비활성 시각이 함께 바뀐다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.transactions.write {
                    CategoryTable.update({ CategoryTable.categoryId eq LEAF }) {
                        it[status] = CategoryStatus.INACTIVE
                        it[CategoryTable.deactivatedAt] = deactivatedAt
                    }
                } shouldBe 1

                val row = db.find(LEAF)
                row[CategoryTable.status] shouldBe CategoryStatus.INACTIVE
                row[CategoryTable.deactivatedAt] shouldBe deactivatedAt
            }
        }

        test("비활성 시각 없이 INACTIVE 로 바꾸면 chk_category_deactivated_at 으로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.violationOf {
                    CategoryTable.update({ CategoryTable.categoryId eq LEAF }) { it[status] = CategoryStatus.INACTIVE }
                } shouldBe "chk_category_deactivated_at"
            }
        }

        test("ACTIVE 에 비활성 시각이 있으면 chk_category_deactivated_at 으로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.violationOf {
                    CategoryTable.update({ CategoryTable.categoryId eq LEAF }) { it[CategoryTable.deactivatedAt] = deactivatedAt }
                } shouldBe "chk_category_deactivated_at"
            }
        }

        test("비활성 시각이 생성 시각보다 이르면 chk_category_deactivated_order 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.violationOf {
                    CategoryTable.update({ CategoryTable.categoryId eq LEAF }) {
                        it[status] = CategoryStatus.INACTIVE
                        it[CategoryTable.deactivatedAt] = CREATED_AT.minusSeconds(1)
                    }
                } shouldBe "chk_category_deactivated_order"
            }
        }

        test("목록에 없는 상태 문자열은 chk_category_status 로 막는다") {
            TestDatabase.migrated("catalog").use { db ->
                db.seedTree()

                db.violationOf {
                    RawCategoryTable.update({ RawCategoryTable.categoryId eq LEAF }) { it[RawCategoryTable.status] = "HIDDEN" }
                } shouldBe "chk_category_status"
            }
        }
    })
