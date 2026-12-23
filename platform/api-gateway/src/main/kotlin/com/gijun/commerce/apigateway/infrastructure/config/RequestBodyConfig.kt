package com.gijun.commerce.apigateway.infrastructure.config

import org.springframework.boot.tomcat.TomcatConnectorCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class RequestBodyConfig {
    @Bean
    fun neverParseRequestBody(): TomcatConnectorCustomizer = TomcatConnectorCustomizer { it.parseBodyMethods = "" }
}
