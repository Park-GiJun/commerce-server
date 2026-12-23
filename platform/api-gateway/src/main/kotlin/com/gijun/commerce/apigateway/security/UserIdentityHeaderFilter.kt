package com.gijun.commerce.apigateway.security

import org.springframework.cloud.gateway.server.mvc.filter.HttpHeadersFilter.RequestHttpHeadersFilter
import org.springframework.core.Ordered
import org.springframework.http.HttpHeaders
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.stereotype.Component
import org.springframework.web.servlet.function.ServerRequest

@Component
class UserIdentityHeaderFilter :
    RequestHttpHeadersFilter,
    Ordered {
    override fun apply(
        input: HttpHeaders,
        request: ServerRequest,
    ): HttpHeaders {
        val headers = HttpHeaders()
        input
            .headerSet()
            .filterNot { (name, _) -> name.startsWith(USER_HEADER_PREFIX, ignoreCase = true) }
            .forEach { (name, values) -> headers.addAll(name, values) }
        authenticatedUserId(request)?.let { headers.set(USER_ID_HEADER, it) }
        return headers
    }

    override fun getOrder(): Int = Ordered.LOWEST_PRECEDENCE

    private fun authenticatedUserId(request: ServerRequest): String? =
        (request.servletRequest().userPrincipal as? JwtAuthenticationToken)?.token?.subject

    private companion object {
        const val USER_HEADER_PREFIX = "X-User-"
        const val USER_ID_HEADER = "X-User-Id"
    }
}
