package com.gijun.commerce.shared.web

import com.gijun.commerce.kernel.exception.ConflictException
import com.gijun.commerce.kernel.exception.DomainException
import com.gijun.commerce.kernel.exception.ForbiddenException
import com.gijun.commerce.kernel.exception.LockedException
import com.gijun.commerce.kernel.exception.NotFoundException
import com.gijun.commerce.kernel.exception.UnauthorizedException
import com.gijun.commerce.kernel.exception.UnavailableException
import com.gijun.commerce.kernel.exception.UnprocessableException
import com.gijun.commerce.kernel.exception.ValidationException
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.beans.ConversionNotSupportedException
import org.springframework.beans.TypeMismatchException
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.ErrorResponse
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.util.DisconnectedClientHelper

private val log = KotlinLogging.logger {}

data class ApiResponse<T>(
    val data: T? = null,
    val error: ApiError? = null,
) {
    companion object {
        fun <T> ok(data: T): ApiResponse<T> = ApiResponse(data = data)

        fun failure(
            code: String,
            message: String,
        ): ApiResponse<Nothing> = ApiResponse(error = ApiError(code, message))
    }
}

data class ApiError(
    val code: String,
    val message: String,
)

@RestControllerAdvice
class GlobalExceptionHandler {
    @ExceptionHandler(DomainException::class)
    fun handleDomain(exception: DomainException): ResponseEntity<ApiResponse<Nothing>> {
        val status = statusOf(exception)
        if (status.is5xxServerError) log.warn(exception) { "서비스 사용 불가 code=${exception.errorCode.code}" }
        return ResponseEntity.status(status).body(ApiResponse.failure(exception.errorCode.code, exception.message))
    }

    @ExceptionHandler(Exception::class)
    fun handleOther(exception: Exception): ResponseEntity<ApiResponse<Nothing>>? =
        when {
            exception is ErrorResponse -> {
                frameworkResponse(exception, exception.statusCode, exception.headers)
            }

            exception is ConversionNotSupportedException -> {
                unexpectedResponse(exception)
            }

            exception is TypeMismatchException || exception is HttpMessageNotReadableException -> {
                frameworkResponse(exception, HttpStatus.BAD_REQUEST, HttpHeaders.EMPTY)
            }

            DisconnectedClientHelper.isClientDisconnectedException(exception) -> {
                null
            }

            else -> {
                unexpectedResponse(exception)
            }
        }

    private fun frameworkResponse(
        exception: Exception,
        status: HttpStatusCode,
        headers: HttpHeaders,
    ): ResponseEntity<ApiResponse<Nothing>> {
        val body =
            if (status.is5xxServerError) {
                log.error(exception) { "프레임워크 예외 status=${status.value()}" }
                ApiResponse.failure(INTERNAL_ERROR, "내부 오류가 발생했다")
            } else {
                log.debug { "프레임워크 예외 status=${status.value()} type=${exception.javaClass.simpleName}" }
                ApiResponse.failure(frameworkCodeOf(status), frameworkMessageOf(status))
            }
        return ResponseEntity.status(status).headers(headers).body(body)
    }

    private fun unexpectedResponse(exception: Exception): ResponseEntity<ApiResponse<Nothing>> {
        log.error(exception) { "처리하지 못한 예외" }
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ApiResponse.failure(INTERNAL_ERROR, "내부 오류가 발생했다"))
    }

    companion object {
        private const val INTERNAL_ERROR = "INTERNAL_ERROR"

        private fun frameworkCodeOf(status: HttpStatusCode): String = HttpStatus.resolve(status.value())?.name ?: "HTTP_${status.value()}"

        private fun frameworkMessageOf(status: HttpStatusCode): String =
            when (status.value()) {
                400 -> "요청 형식이 잘못됐다"
                404 -> "요청한 경로가 없다"
                405 -> "허용하지 않는 메서드다"
                406 -> "응답 형식을 맞출 수 없다"
                415 -> "지원하지 않는 본문 형식이다"
                else -> "요청을 처리할 수 없다"
            }

        fun statusOf(exception: DomainException): HttpStatus =
            when (exception) {
                is ValidationException -> HttpStatus.BAD_REQUEST
                is UnauthorizedException -> HttpStatus.UNAUTHORIZED
                is ForbiddenException -> HttpStatus.FORBIDDEN
                is NotFoundException -> HttpStatus.NOT_FOUND
                is ConflictException -> HttpStatus.CONFLICT
                is LockedException -> HttpStatus.LOCKED
                is UnavailableException -> HttpStatus.SERVICE_UNAVAILABLE
                is UnprocessableException -> HttpStatus.UNPROCESSABLE_CONTENT
            }
    }
}
