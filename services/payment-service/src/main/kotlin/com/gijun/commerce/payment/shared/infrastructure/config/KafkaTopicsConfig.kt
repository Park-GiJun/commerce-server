package com.gijun.commerce.payment.shared.infrastructure.config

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
                CommerceTopics.ORDER_CONFIRMED_V1,
                CommerceTopics.ORDER_CANCELLED_V1,
            ),
        )
}
