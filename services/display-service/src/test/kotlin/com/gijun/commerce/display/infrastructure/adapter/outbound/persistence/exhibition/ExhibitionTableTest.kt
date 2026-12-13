package com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.exhibition

import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.ADMIN
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.CREATED_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.ENDED_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.ENDS_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.PUBLISHED_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.STARTS_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.id
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.insertExhibition
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

@DisplayName("기획전 표")
class ExhibitionTableTest :
    FunSpec({
        suspend fun TestDatabase.addProduct(
            position: Int,
            productId: String,
            exhibitionId: String = id(1),
        ): String? =
            violationOf {
                ExhibitionProductTable.insert {
                    it[ExhibitionProductTable.exhibitionId] = exhibitionId
                    it[ExhibitionProductTable.position] = position.toShort()
                    it[ExhibitionProductTable.productId] = productId
                }
            }

        test("넣은 DRAFT 기획전을 읽으면 값이 그대로이고 상품이 순서대로 읽힌다") {
            TestDatabase.migrated("display").use { db ->
                db.insertExhibition(displayOrder = 3, productIds = listOf("P0007", "P0002", "P0005"))

                val row =
                    db.transactions.read {
                        ExhibitionTable.selectAll().where { ExhibitionTable.exhibitionId eq id(1) }.single()
                    }
                row[ExhibitionTable.title] shouldBe "방송 시작 세트"
                row[ExhibitionTable.description] shouldBe "마이크부터 조명까지"
                row[ExhibitionTable.startsAt] shouldBe STARTS_AT
                row[ExhibitionTable.endsAt] shouldBe ENDS_AT
                row[ExhibitionTable.displayOrder] shouldBe 3.toShort()
                row[ExhibitionTable.status] shouldBe DisplayStatus.DRAFT
                row[ExhibitionTable.createdAt] shouldBe CREATED_AT
                row[ExhibitionTable.createdBy] shouldBe ADMIN
                row[ExhibitionTable.updatedAt] shouldBe CREATED_AT
                row[ExhibitionTable.updatedBy] shouldBe ADMIN
                row[ExhibitionTable.publishedAt] shouldBe null
                row[ExhibitionTable.endedAt] shouldBe null

                db.transactions.read {
                    ExhibitionProductTable
                        .selectAll()
                        .where { ExhibitionProductTable.exhibitionId eq id(1) }
                        .orderBy(ExhibitionProductTable.position to SortOrder.ASC)
                        .map { it[ExhibitionProductTable.position].toInt() to it[ExhibitionProductTable.productId] }
                        .toList()
                } shouldContainExactly listOf(1 to "P0007", 2 to "P0002", 3 to "P0005")
            }
        }

        test("설명은 비어 있어도 된다") {
            TestDatabase.migrated("display").use { db ->
                db.violationOf { db.insertExhibition(description = "") } shouldBe null
            }
        }

        test("상태와 시각의 짝이 어긋나면 chk_exhibition_status_times 로 막고, 맞으면 받는다") {
            TestDatabase.migrated("display").use { db ->
                db.insertExhibition()

                db.violationOf {
                    ExhibitionTable.update({ ExhibitionTable.exhibitionId eq id(1) }) { it[status] = DisplayStatus.PUBLISHED }
                } shouldBe "chk_exhibition_status_times"
                db.violationOf {
                    ExhibitionTable.update({ ExhibitionTable.exhibitionId eq id(1) }) { it[endedAt] = ENDED_AT }
                } shouldBe "chk_exhibition_status_times"
                db.violationOf {
                    ExhibitionTable.update({ ExhibitionTable.exhibitionId eq id(1) }) {
                        it[status] = DisplayStatus.PUBLISHED
                        it[publishedAt] = PUBLISHED_AT
                    }
                } shouldBe null
                db.violationOf {
                    ExhibitionTable.update({ ExhibitionTable.exhibitionId eq id(1) }) {
                        it[status] = DisplayStatus.ENDED
                        it[endedAt] = ENDED_AT
                    }
                } shouldBe null
            }
        }

        test("기간 · 노출 순서 · 제목 · 설명 · ID 의 규칙을 제약으로 막는다") {
            TestDatabase.migrated("display").use { db ->
                db.violationOf { db.insertExhibition(startsAt = ENDS_AT, endsAt = STARTS_AT) } shouldBe "chk_exhibition_period"
                db.violationOf { db.insertExhibition(displayOrder = 1_000) } shouldBe "chk_exhibition_display_order"
                db.violationOf { db.insertExhibition(title = "") } shouldBe "chk_exhibition_title"
                db.violationOf { db.insertExhibition(title = " 방송") } shouldBe "chk_exhibition_title"
                db.violationOf { db.insertExhibition(description = "설명 ") } shouldBe "chk_exhibition_description"
                db.violationOf { db.insertExhibition(exhibitionId = "exhibition-1") } shouldBe "chk_exhibition_exhibition_id"
                db.insertExhibition()
                db.violationOf { db.insertExhibition() } shouldBe "pk_exhibition"
            }
        }

        test("기획전 상품은 자리 1~20, 자리 하나에 상품 하나, 기획전 하나에 같은 상품은 한 번이다") {
            TestDatabase.migrated("display").use { db ->
                db.insertExhibition(productIds = listOf("P0001"))

                db.addProduct(0, "P0002") shouldBe "chk_exhibition_product_position"
                db.addProduct(21, "P0002") shouldBe "chk_exhibition_product_position"
                db.addProduct(1, "P0002") shouldBe "pk_exhibition_product"
                db.addProduct(2, "P0001") shouldBe "uq_exhibition_product_product"
                db.addProduct(2, "mug") shouldBe "chk_exhibition_product_product_id"
                db.addProduct(20, "P0002") shouldBe null
            }
        }

        test("없는 기획전에는 상품을 넣지 못하고, 사본이 없는 상품 번호는 표가 막지 않는다") {
            TestDatabase.migrated("display").use { db ->
                db.insertExhibition()

                db.addProduct(1, "P0001", exhibitionId = id(2)) shouldBe "fk_exhibition_product_exhibition"
                db.addProduct(1, "P9999") shouldBe null
            }
        }
    })
