package com.gijun.commerce.display.application.handler

import com.gijun.commerce.display.application.dto.condition.AdminDisplayListCondition
import com.gijun.commerce.display.application.dto.condition.VisiblePromotionCondition
import com.gijun.commerce.display.application.dto.query.ListAdminPromotionsQuery
import com.gijun.commerce.display.application.dto.result.AdminPromotionPageResult
import com.gijun.commerce.display.application.dto.result.PromotionResult
import com.gijun.commerce.display.application.dto.result.VisiblePromotionsResult
import com.gijun.commerce.display.application.port.inbound.GetVisiblePromotionsUseCase
import com.gijun.commerce.display.application.port.inbound.ListAdminPromotionsUseCase
import com.gijun.commerce.display.application.port.outbound.persistence.PromotionQueryPersistencePort
import com.gijun.commerce.display.domain.display.service.DisplayVisibility
import com.gijun.commerce.display.domain.promotion.enums.PromotionPlacement
import com.gijun.commerce.shared.application.port.outbound.TransactionPort
import java.time.Clock
import org.springframework.stereotype.Service

@Service
class PromotionQueryHandler(
    private val transactions: TransactionPort,
    private val promotions: PromotionQueryPersistencePort,
    private val clock: Clock,
) : GetVisiblePromotionsUseCase,
    ListAdminPromotionsUseCase {
    override suspend fun getVisiblePromotions(): VisiblePromotionsResult {
        val now = clock.instant()
        return transactions.query {
            val strips =
                promotions.findVisible(VisiblePromotionCondition(PromotionPlacement.STRIP, now, DisplayVisibility.STRIP_LIMIT))
            val banners =
                promotions.findVisible(VisiblePromotionCondition(PromotionPlacement.BANNER, now, DisplayVisibility.BANNER_LIMIT))
            VisiblePromotionsResult(strips.firstOrNull()?.let(PromotionResult::from), banners.map(PromotionResult::from))
        }
    }

    override suspend fun listAdminPromotions(query: ListAdminPromotionsQuery): AdminPromotionPageResult {
        val now = clock.instant()
        val rows =
            transactions.query {
                promotions.findAll(AdminDisplayListCondition(query.status, query.cursor, query.size.value + 1))
            }
        return AdminPromotionPageResult.of(rows, query.size, now)
    }
}
