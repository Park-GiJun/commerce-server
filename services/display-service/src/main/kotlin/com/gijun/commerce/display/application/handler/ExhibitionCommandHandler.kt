package com.gijun.commerce.display.application.handler

import com.gijun.commerce.display.application.dto.command.CreateExhibitionCommand
import com.gijun.commerce.display.application.dto.command.EndExhibitionCommand
import com.gijun.commerce.display.application.dto.command.PublishExhibitionCommand
import com.gijun.commerce.display.application.dto.result.AdminExhibitionResult
import com.gijun.commerce.display.application.dto.result.DisplayProductResult
import com.gijun.commerce.display.application.port.inbound.CreateExhibitionUseCase
import com.gijun.commerce.display.application.port.inbound.EndExhibitionUseCase
import com.gijun.commerce.display.application.port.inbound.PublishExhibitionUseCase
import com.gijun.commerce.display.application.port.outbound.persistence.ExhibitionCommandPersistencePort
import com.gijun.commerce.display.application.port.outbound.persistence.ProductCopyQueryPersistencePort
import com.gijun.commerce.display.domain.exhibition.exception.ExhibitionNotFoundException
import com.gijun.commerce.display.domain.exhibition.exception.ProductNotDisplayableException
import com.gijun.commerce.display.domain.exhibition.model.ExhibitionModel
import com.gijun.commerce.shared.application.port.outbound.TransactionPort
import java.time.Clock
import org.springframework.stereotype.Service

@Service
class ExhibitionCommandHandler(
    private val transactions: TransactionPort,
    private val exhibitions: ExhibitionCommandPersistencePort,
    private val productCopies: ProductCopyQueryPersistencePort,
    private val clock: Clock,
) : CreateExhibitionUseCase,
    PublishExhibitionUseCase,
    EndExhibitionUseCase {
    override suspend fun createExhibition(command: CreateExhibitionCommand): AdminExhibitionResult {
        val now = clock.instant()
        return transactions.write {
            val copies = productCopies.findByIds(command.products.productIds).associateBy { it.productId }
            val missing = command.products.productIds.filterNot { it in copies }
            if (missing.isNotEmpty()) throw ProductNotDisplayableException(missing.map { it.value })
            val exhibition =
                ExhibitionModel.create(
                    exhibitionId = exhibitions.nextExhibitionId(),
                    title = command.title,
                    description = command.description,
                    period = command.period,
                    displayOrder = command.displayOrder,
                    products = command.products,
                    createdAt = now,
                    createdBy = command.actorId,
                )
            exhibitions.insert(exhibition)
            AdminExhibitionResult.of(exhibition, now, DisplayProductResult.listOf(exhibition, copies))
        }
    }

    override suspend fun publishExhibition(command: PublishExhibitionCommand): AdminExhibitionResult {
        val now = clock.instant()
        return transactions.write {
            val exhibition =
                exhibitions.findByIdForUpdate(command.exhibitionId) ?: throw ExhibitionNotFoundException(command.exhibitionId.value)
            val published = exhibition.publish(publishedAt = now, publishedBy = command.actorId)
            check(exhibitions.updateStatus(published, from = exhibition.status)) {
                "잠근 기획전을 공개로 바꾸지 못했다: ${exhibition.exhibitionId}"
            }
            AdminExhibitionResult.of(published, now)
        }
    }

    override suspend fun endExhibition(command: EndExhibitionCommand): AdminExhibitionResult {
        val now = clock.instant()
        return transactions.write {
            val exhibition =
                exhibitions.findByIdForUpdate(command.exhibitionId) ?: throw ExhibitionNotFoundException(command.exhibitionId.value)
            val ended = exhibition.end(endedAt = now, endedBy = command.actorId)
            if (ended != exhibition) {
                check(exhibitions.updateStatus(ended, from = exhibition.status)) {
                    "잠근 기획전을 종료로 바꾸지 못했다: ${exhibition.exhibitionId}"
                }
            }
            AdminExhibitionResult.of(ended, now)
        }
    }
}
