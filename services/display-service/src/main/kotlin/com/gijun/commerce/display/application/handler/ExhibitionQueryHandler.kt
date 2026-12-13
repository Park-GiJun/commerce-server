package com.gijun.commerce.display.application.handler

import com.gijun.commerce.display.application.dto.condition.AdminDisplayListCondition
import com.gijun.commerce.display.application.dto.condition.VisibleExhibitionCondition
import com.gijun.commerce.display.application.dto.query.GetAdminExhibitionQuery
import com.gijun.commerce.display.application.dto.query.GetExhibitionQuery
import com.gijun.commerce.display.application.dto.query.ListAdminExhibitionsQuery
import com.gijun.commerce.display.application.dto.result.AdminExhibitionPageResult
import com.gijun.commerce.display.application.dto.result.AdminExhibitionResult
import com.gijun.commerce.display.application.dto.result.DisplayProductResult
import com.gijun.commerce.display.application.dto.result.ExhibitionResult
import com.gijun.commerce.display.application.port.inbound.GetAdminExhibitionUseCase
import com.gijun.commerce.display.application.port.inbound.GetExhibitionUseCase
import com.gijun.commerce.display.application.port.inbound.GetVisibleExhibitionsUseCase
import com.gijun.commerce.display.application.port.inbound.ListAdminExhibitionsUseCase
import com.gijun.commerce.display.application.port.outbound.persistence.ExhibitionQueryPersistencePort
import com.gijun.commerce.display.application.port.outbound.persistence.ProductCopyQueryPersistencePort
import com.gijun.commerce.display.domain.display.service.DisplayVisibility
import com.gijun.commerce.display.domain.exhibition.exception.ExhibitionNotFoundException
import com.gijun.commerce.shared.application.port.outbound.TransactionPort
import java.time.Clock
import org.springframework.stereotype.Service

@Service
class ExhibitionQueryHandler(
    private val transactions: TransactionPort,
    private val exhibitions: ExhibitionQueryPersistencePort,
    private val productCopies: ProductCopyQueryPersistencePort,
    private val clock: Clock,
) : GetVisibleExhibitionsUseCase,
    GetExhibitionUseCase,
    ListAdminExhibitionsUseCase,
    GetAdminExhibitionUseCase {
    override suspend fun getVisibleExhibitions(): List<ExhibitionResult> {
        val now = clock.instant()
        return transactions.query {
            val visible = exhibitions.findVisible(VisibleExhibitionCondition(now, DisplayVisibility.EXHIBITION_LIMIT))
            val preview =
                visible.flatMap { it.products.productIds.take(DisplayVisibility.EXHIBITION_PREVIEW_PRODUCTS) }.toSet()
            val copies = productCopies.findByIds(preview).associateBy { it.productId }
            visible.map { ExhibitionResult.of(it, DisplayProductResult.listOf(it, copies, DisplayVisibility.EXHIBITION_PREVIEW_PRODUCTS)) }
        }
    }

    override suspend fun getExhibition(query: GetExhibitionQuery): ExhibitionResult {
        val now = clock.instant()
        return transactions.query {
            val exhibition =
                exhibitions.findById(query.exhibitionId)?.takeIf { it.isVisible(now) }
                    ?: throw ExhibitionNotFoundException(query.exhibitionId.value)
            val copies = productCopies.findByIds(exhibition.products.productIds).associateBy { it.productId }
            ExhibitionResult.of(exhibition, DisplayProductResult.listOf(exhibition, copies))
        }
    }

    override suspend fun listAdminExhibitions(query: ListAdminExhibitionsQuery): AdminExhibitionPageResult {
        val now = clock.instant()
        val rows =
            transactions.query {
                exhibitions.findAll(AdminDisplayListCondition(query.status, query.cursor, query.size.value + 1))
            }
        return AdminExhibitionPageResult.of(rows, query.size, now)
    }

    override suspend fun getAdminExhibition(query: GetAdminExhibitionQuery): AdminExhibitionResult {
        val now = clock.instant()
        return transactions.query {
            val exhibition = exhibitions.findById(query.exhibitionId) ?: throw ExhibitionNotFoundException(query.exhibitionId.value)
            val copies = productCopies.findByIds(exhibition.products.productIds).associateBy { it.productId }
            AdminExhibitionResult.of(exhibition, now, DisplayProductResult.listOf(exhibition, copies))
        }
    }
}
