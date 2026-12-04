package com.gijun.commerce.order.shared.infrastructure.config

import com.gijun.commerce.contracts.CommerceTopics
import com.gijun.commerce.shared.infrastructure.kafka.RequiredTopics
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class KafkaTopicsConfig {
    @Bean
    fun requiredTopics(): RequiredTopics =
        RequiredTopics(
            CommerceTopics.withDlt(
                CommerceTopics.PRODUCT_PUBLISHED_V1,
                CommerceTopics.RESERVATION_RESERVED_V1,
                CommerceTopics.RESERVATION_REJECTED_V1,
                CommerceTopics.PAYMENT_APPROVED_V1,
                CommerceTopics.PAYMENT_DECLINED_V1,
                CommerceTopics.SHIPMENT_SHIPPED_V1,
                CommerceTopics.SHIPMENT_DELIVERED_V1,
            ),
        )
}
