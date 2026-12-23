package com.gijun.commerce.apigateway.infrastructure.web

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import java.net.SocketTimeoutException
import org.springframework.core.Ordered
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.stereotype.Component
import org.springframework.web.client.HttpServerErrorException
import org.springframework.web.servlet.HandlerExceptionResolver
import org.springframework.web.servlet.ModelAndView

@Component
class ProxyFailureResolver :
    HandlerExceptionResolver,
    Ordered {
    override fun resolveException(
        request: HttpServletRequest,
        response: HttpServletResponse,
        handler: Any?,
        ex: Exception,
    ): ModelAndView? {
        val status = statusOf(ex)
        if (status == null || response.isCommitted) return null
        response.reset()
        response.sendError(status.value())
        return ModelAndView()
    }

    override fun getOrder(): Int = Ordered.HIGHEST_PRECEDENCE

    private fun statusOf(ex: Exception): HttpStatusCode? =
        when {
            ex is HttpServerErrorException -> ex.statusCode
            generateSequence<Throwable>(ex) { it.cause }.any { it is SocketTimeoutException } -> HttpStatus.GATEWAY_TIMEOUT
            else -> null
        }
}
