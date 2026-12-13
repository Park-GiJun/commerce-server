package com.gijun.commerce.display.application.handler

import com.gijun.commerce.display.application.dto.command.ApplyProductPublishedCommand
import com.gijun.commerce.display.application.dto.command.BackfillProductCopiesCommand
import com.gijun.commerce.display.application.dto.result.BackfillProductCopiesResult
import com.gijun.commerce.display.application.port.inbound.ApplyProductPublishedUseCase
import com.gijun.commerce.display.application.port.inbound.BackfillProductCopiesUseCase
import com.gijun.commerce.display.application.port.outbound.client.CatalogProductClientPort
import com.gijun.commerce.display.application.port.outbound.persistence.ProductCopyBackfillPersistencePort
import com.gijun.commerce.display.application.port.outbound.persistence.ProductCopyCommandPersistencePort
import com.gijun.commerce.shared.application.port.outbound.ProcessedEventPersistencePort
import com.gijun.commerce.shared.application.port.outbound.TransactionPort
import java.time.Clock
import org.springframework.stereotype.Service

@Service
class ProductCopyCommandHandler(
    private val transactions: TransactionPort,
    private val copies: ProductCopyCommandPersistencePort,
    private val backfills: ProductCopyBackfillPersistencePort,
    private val processedEvents: ProcessedEventPersistencePort,
    private val catalog: CatalogProductClientPort,
    private val clock: Clock,
) : ApplyProductPublishedUseCase,
    BackfillProductCopiesUseCase {
    override suspend fun applyProductPublished(command: ApplyProductPublishedCommand) {
        transactions.write {
            if (processedEvents.markProcessed(PRODUCT_PUBLISHED_CONSUMER, command.eventId)) {
                copies.upsert(command.copy)
            }
        }
    }

    override suspend fun backfillNextPage(command: BackfillProductCopiesCommand): BackfillProductCopiesResult {
        val progress = transactions.read { backfills.find() }
        if (progress?.isCompleted == true) return BackfillProductCopiesResult.ALREADY_COMPLETED
        val page = catalog.fetchPublishedProducts(command.pageSize, progress?.nextCursor)
        val now = clock.instant()
        return transactions.write {
            if (progress == null) backfills.start(now)
            val inserted = copies.insertIfAbsent(page.items)
            val nextCursor = page.nextCursor
            if (nextCursor == null) backfills.complete(now) else backfills.advance(nextCursor)
            BackfillProductCopiesResult(inserted = inserted, completed = nextCursor == null)
        }
    }

    companion object {
        const val PRODUCT_PUBLISHED_CONSUMER = "display-service.product-published"
    }
}
