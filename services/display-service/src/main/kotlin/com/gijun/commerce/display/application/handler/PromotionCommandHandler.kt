package com.gijun.commerce.display.application.handler

import com.gijun.commerce.display.application.dto.command.CreatePromotionCommand
import com.gijun.commerce.display.application.dto.command.EndPromotionCommand
import com.gijun.commerce.display.application.dto.command.PublishPromotionCommand
import com.gijun.commerce.display.application.dto.result.AdminPromotionResult
import com.gijun.commerce.display.application.port.inbound.CreatePromotionUseCase
import com.gijun.commerce.display.application.port.inbound.EndPromotionUseCase
import com.gijun.commerce.display.application.port.inbound.PublishPromotionUseCase
import com.gijun.commerce.display.application.port.outbound.persistence.PromotionCommandPersistencePort
import com.gijun.commerce.display.domain.promotion.exception.PromotionNotFoundException
import com.gijun.commerce.display.domain.promotion.model.PromotionModel
import com.gijun.commerce.shared.application.port.outbound.TransactionPort
import java.time.Clock
import org.springframework.stereotype.Service

@Service
class PromotionCommandHandler(
    private val transactions: TransactionPort,
    private val promotions: PromotionCommandPersistencePort,
    private val clock: Clock,
) : CreatePromotionUseCase,
    PublishPromotionUseCase,
    EndPromotionUseCase {
    override suspend fun createPromotion(command: CreatePromotionCommand): AdminPromotionResult {
        val now = clock.instant()
        return transactions.write {
            val promotion =
                PromotionModel.create(
                    promotionId = promotions.nextPromotionId(),
                    placement = command.placement,
                    title = command.title,
                    imageUrl = command.imageUrl,
                    linkUrl = command.linkUrl,
                    period = command.period,
                    displayOrder = command.displayOrder,
                    createdAt = now,
                    createdBy = command.actorId,
                )
            promotions.insert(promotion)
            AdminPromotionResult.of(promotion, now)
        }
    }

    override suspend fun publishPromotion(command: PublishPromotionCommand): AdminPromotionResult {
        val now = clock.instant()
        return transactions.write {
            val promotion =
                promotions.findByIdForUpdate(command.promotionId) ?: throw PromotionNotFoundException(command.promotionId.value)
            val published = promotion.publish(publishedAt = now, publishedBy = command.actorId)
            check(promotions.updateStatus(published, from = promotion.status)) { "잠근 행사를 공개로 바꾸지 못했다: ${promotion.promotionId}" }
            AdminPromotionResult.of(published, now)
        }
    }

    override suspend fun endPromotion(command: EndPromotionCommand): AdminPromotionResult {
        val now = clock.instant()
        return transactions.write {
            val promotion =
                promotions.findByIdForUpdate(command.promotionId) ?: throw PromotionNotFoundException(command.promotionId.value)
            val ended = promotion.end(endedAt = now, endedBy = command.actorId)
            if (ended != promotion) {
                check(promotions.updateStatus(ended, from = promotion.status)) { "잠근 행사를 종료로 바꾸지 못했다: ${promotion.promotionId}" }
            }
            AdminPromotionResult.of(ended, now)
        }
    }
}
