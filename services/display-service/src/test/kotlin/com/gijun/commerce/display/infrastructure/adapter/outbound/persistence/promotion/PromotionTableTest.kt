package com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.promotion

import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.promotion.enums.PromotionPlacement
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.ADMIN
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.CREATED_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.EDITOR
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.ENDED_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.ENDS_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.PUBLISHED_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.STARTS_AT
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.id
import com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.DisplayFixtures.insertPromotion
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.statements.UpdateStatement
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

private object RawPromotionTable : Table("promotion") {
    val promotionId = varchar("promotion_id", 36)
    val placement = varchar("placement", 16)
    val status = varchar("status", 16)
}

@DisplayName("행사 표")
class PromotionTableTest :
    FunSpec({
        suspend fun TestDatabase.find(promotionId: String = id(1)): ResultRow =
            transactions.read { PromotionTable.selectAll().where { PromotionTable.promotionId eq promotionId }.single() }

        suspend fun TestDatabase.violationOfUpdate(body: PromotionTable.(UpdateStatement) -> Unit): String? =
            violationOf { PromotionTable.update({ PromotionTable.promotionId eq id(1) }) { body(it) } }

        test("넣은 DRAFT 배너를 읽으면 값이 그대로이고 공개 · 종료 시각이 없다") {
            TestDatabase.migrated("display").use { db ->
                db.insertPromotion(linkUrl = "/exhibitions/${id(9)}", displayOrder = 7)

                val row = db.find()

                row[PromotionTable.promotionId] shouldBe id(1)
                row[PromotionTable.placement] shouldBe PromotionPlacement.BANNER
                row[PromotionTable.title] shouldBe "방송 시작 세트"
                row[PromotionTable.imageUrl] shouldBe "/images/banners/stream.webp"
                row[PromotionTable.linkUrl] shouldBe "/exhibitions/${id(9)}"
                row[PromotionTable.startsAt] shouldBe STARTS_AT
                row[PromotionTable.endsAt] shouldBe ENDS_AT
                row[PromotionTable.displayOrder] shouldBe 7.toShort()
                row[PromotionTable.status] shouldBe DisplayStatus.DRAFT
                row[PromotionTable.createdAt] shouldBe CREATED_AT
                row[PromotionTable.createdBy] shouldBe ADMIN
                row[PromotionTable.updatedAt] shouldBe CREATED_AT
                row[PromotionTable.updatedBy] shouldBe ADMIN
                row[PromotionTable.publishedAt] shouldBe null
                row[PromotionTable.endedAt] shouldBe null
            }
        }

        test("띠는 이미지와 연결 주소 없이 들어간다") {
            TestDatabase.migrated("display").use { db ->
                db.insertPromotion(placement = PromotionPlacement.STRIP, imageUrl = null)

                val row = db.find()
                row[PromotionTable.placement] shouldBe PromotionPlacement.STRIP
                row[PromotionTable.imageUrl] shouldBe null
                row[PromotionTable.linkUrl] shouldBe null
            }
        }

        test("공개하고 종료하면 상태 · 시각 · 고친 사람이 함께 바뀌고 만든 값은 그대로다") {
            TestDatabase.migrated("display").use { db ->
                db.insertPromotion()

                db.violationOfUpdate {
                    it[status] = DisplayStatus.PUBLISHED
                    it[publishedAt] = PUBLISHED_AT
                    it[updatedAt] = PUBLISHED_AT
                    it[updatedBy] = EDITOR
                } shouldBe null
                db.violationOfUpdate {
                    it[status] = DisplayStatus.ENDED
                    it[endedAt] = ENDED_AT
                    it[updatedAt] = ENDED_AT
                } shouldBe null

                val row = db.find()
                row[PromotionTable.status] shouldBe DisplayStatus.ENDED
                row[PromotionTable.publishedAt] shouldBe PUBLISHED_AT
                row[PromotionTable.endedAt] shouldBe ENDED_AT
                row[PromotionTable.updatedAt] shouldBe ENDED_AT
                row[PromotionTable.updatedBy] shouldBe EDITOR
                row[PromotionTable.createdAt] shouldBe CREATED_AT
                row[PromotionTable.createdBy] shouldBe ADMIN
            }
        }

        test("초안을 버리면 공개 시각 없이 ENDED 가 된다") {
            TestDatabase.migrated("display").use { db ->
                db.insertPromotion()

                db.violationOfUpdate {
                    it[status] = DisplayStatus.ENDED
                    it[endedAt] = ENDED_AT
                } shouldBe null
            }
        }

        test("상태와 시각의 짝이 어긋나면 chk_promotion_status_times 로 막는다") {
            TestDatabase.migrated("display").use { db ->
                db.insertPromotion()

                db.violationOfUpdate { it[status] = DisplayStatus.PUBLISHED } shouldBe "chk_promotion_status_times"
                db.violationOfUpdate { it[publishedAt] = PUBLISHED_AT } shouldBe "chk_promotion_status_times"
                db.violationOfUpdate { it[endedAt] = ENDED_AT } shouldBe "chk_promotion_status_times"
                db.violationOfUpdate { it[status] = DisplayStatus.ENDED } shouldBe "chk_promotion_status_times"
                db.violationOfUpdate {
                    it[status] = DisplayStatus.PUBLISHED
                    it[publishedAt] = PUBLISHED_AT
                    it[endedAt] = ENDED_AT
                } shouldBe "chk_promotion_status_times"
            }
        }

        test("이미지 없는 배너는 chk_promotion_banner_image 로 막는다") {
            TestDatabase.migrated("display").use { db ->
                db.violationOf { db.insertPromotion(imageUrl = null) } shouldBe "chk_promotion_banner_image"
            }
        }

        test("시작이 끝보다 앞이 아니면 chk_promotion_period 로 막는다") {
            TestDatabase.migrated("display").use { db ->
                db.violationOf { db.insertPromotion(startsAt = ENDS_AT, endsAt = ENDS_AT) } shouldBe "chk_promotion_period"
                db.violationOf { db.insertPromotion(startsAt = ENDS_AT, endsAt = STARTS_AT) } shouldBe "chk_promotion_period"
            }
        }

        test("노출 순서는 0~999 만 받는다") {
            TestDatabase.migrated("display").use { db ->
                db.violationOf { db.insertPromotion(displayOrder = -1) } shouldBe "chk_promotion_display_order"
                db.violationOf { db.insertPromotion(displayOrder = 1_000) } shouldBe "chk_promotion_display_order"
                db.violationOf { db.insertPromotion(promotionId = id(2), displayOrder = 0) } shouldBe null
                db.violationOf { db.insertPromotion(promotionId = id(3), displayOrder = 999) } shouldBe null
            }
        }

        test("제목이 비었거나 앞뒤에 공백이 있으면 chk_promotion_title 로 막는다") {
            TestDatabase.migrated("display").use { db ->
                listOf("", " 마우스 주간", "마우스 주간 ", "\t마우스 주간", "마우스 주간\n").forEach { title ->
                    db.violationOf { db.insertPromotion(title = title) } shouldBe "chk_promotion_title"
                }
                db.violationOf { db.insertPromotion(title = "마우스 주간") } shouldBe null
            }
        }

        test("빈 이미지 주소 · 빈 연결 주소는 막는다") {
            TestDatabase.migrated("display").use { db ->
                db.violationOf { db.insertPromotion(imageUrl = "") } shouldBe "chk_promotion_image_url"
                db.violationOf { db.insertPromotion(linkUrl = "") } shouldBe "chk_promotion_link_url"
            }
        }

        test("같은 ID 는 pk_promotion 으로 한 번만 들어가고, UUID 꼴이 아니면 chk_promotion_promotion_id 로 막는다") {
            TestDatabase.migrated("display").use { db ->
                db.insertPromotion()

                db.violationOf { db.insertPromotion() } shouldBe "pk_promotion"
                listOf("promotion-1", id(2).replace('0', 'A'), id(2).dropLast(1)).forEach { bad ->
                    db.violationOf { db.insertPromotion(promotionId = bad) } shouldBe "chk_promotion_promotion_id"
                }
            }
        }

        test("목록에 없는 자리 · 상태 문자열은 막는다") {
            TestDatabase.migrated("display").use { db ->
                db.insertPromotion()

                db.violationOf {
                    RawPromotionTable.update({ RawPromotionTable.promotionId eq id(1) }) { it[placement] = "POPUP" }
                } shouldBe "chk_promotion_placement"
                db.violationOf {
                    RawPromotionTable.update({ RawPromotionTable.promotionId eq id(1) }) { it[status] = "HIDDEN" }
                } shouldBe "chk_promotion_status"
            }
        }

        test("고친 시각이 만든 시각보다 이르면 chk_promotion_updated_order 로 막는다") {
            TestDatabase.migrated("display").use { db ->
                db.insertPromotion()

                db.violationOfUpdate { it[updatedAt] = CREATED_AT.minusSeconds(1) } shouldBe "chk_promotion_updated_order"
            }
        }
    })
