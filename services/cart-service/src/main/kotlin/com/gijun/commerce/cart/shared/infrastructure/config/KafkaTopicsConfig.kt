package com.gijun.commerce.cart.shared.infrastructure.config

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
                CommerceTopics.ORDER_CONFIRMED_V1,
            ),
        )
}
