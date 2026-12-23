package com.gijun.commerce.shared.infrastructure.persistence

import org.postgresql.util.PSQLException

object ConstraintViolations {
    fun nameOf(throwable: Throwable): String? =
        generateSequence(throwable) { it.cause.takeIf { cause -> cause !== it } }
            .filterIsInstance<PSQLException>()
            .firstNotNullOfOrNull { it.serverErrorMessage?.constraint }
}
