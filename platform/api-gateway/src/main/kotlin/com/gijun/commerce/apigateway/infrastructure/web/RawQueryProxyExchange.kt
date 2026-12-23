package com.gijun.commerce.apigateway.infrastructure.web

import java.net.URI
import org.springframework.cloud.gateway.server.mvc.config.GatewayMvcProperties
import org.springframework.cloud.gateway.server.mvc.handler.ProxyExchange
import org.springframework.cloud.gateway.server.mvc.handler.RestClientProxyExchange
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.servlet.function.ServerResponse

@Component
class RawQueryProxyExchange(
    restClientBuilder: RestClient.Builder,
    properties: GatewayMvcProperties,
) : RestClientProxyExchange(restClientBuilder.build(), properties) {
    override fun exchange(request: ProxyExchange.Request): ServerResponse {
        val uri = checkNotNull(request.uri)
        val rawQuery = request.serverRequest.servletRequest().queryString
        val rawUri = URI.create(uri.toString().substringBefore('?') + rawQuery?.let { "?$it" }.orEmpty())
        val rawQueryRequest = request(request.serverRequest).method(request.method).headers(request.headers).uri(rawUri)
        request.responseConsumers.forEach(rawQueryRequest::responseConsumer)
        return super.exchange(rawQueryRequest.build())
    }
}
