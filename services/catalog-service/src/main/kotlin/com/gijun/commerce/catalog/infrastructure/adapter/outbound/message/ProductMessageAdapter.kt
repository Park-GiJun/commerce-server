package com.gijun.commerce.catalog.infrastructure.adapter.outbound.message

import com.gijun.commerce.catalog.application.port.outbound.message.ProductMessagePort
import com.gijun.commerce.catalog.domain.product.model.ProductModel
import com.gijun.commerce.contracts.CommerceTopics
import com.gijun.commerce.contracts.ContractJson
import com.gijun.commerce.contracts.EventEnvelope
import com.gijun.commerce.contracts.EventIds
import com.gijun.commerce.contracts.message.ProductPublishedV1
import com.gijun.commerce.shared.infrastructure.persistence.outbox.OutboxAppender
import org.springframework.stereotype.Component

@Component
class ProductMessageAdapter(
    private val outbox: OutboxAppender,
) : ProductMessagePort {
    override suspend fun productPublished(product: ProductModel) {
        val publishedAt = checkNotNull(product.publishedAt) { "공개되지 않은 상품은 공개 이벤트를 내지 않는다: ${product.productId}" }
        val envelope =
            EventEnvelope.forTopic(
                topic = CommerceTopics.PRODUCT_PUBLISHED_V1,
                eventId = EventIds.productPublished(product.productId),
                occurredAt = publishedAt,
                producer = PRODUCER,
                payload =
                    ProductPublishedV1(
                        productId = product.productId,
                        name = product.name.value,
                        price = product.price,
                        imageUrl = product.imageUrl,
                        categoryId = product.categoryId,
                        publishedAt = publishedAt,
                    ),
            )
        outbox.append(topic = CommerceTopics.PRODUCT_PUBLISHED_V1, key = product.productId.value, payload = ContractJson.write(envelope))
    }

    private companion object {
        const val PRODUCER = "catalog-service"
    }
}
