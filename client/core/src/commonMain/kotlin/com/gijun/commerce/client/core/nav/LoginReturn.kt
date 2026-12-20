package com.gijun.commerce.client.core.nav

object LoginReturn {
    const val NEXT = "next"

    fun loginUrl(from: String): String =
        if (isReturnable(from)) Route.LOGIN_URL + "?" + NEXT + "=" + PercentCodec.encode(from) else Route.LOGIN_URL

    fun next(search: String): String = PercentCodec.query(search)[NEXT]?.takeIf { isReturnable(it) } ?: Route.MAIN_URL

    private fun isReturnable(url: String): Boolean =
        url.startsWith("/") &&
            !url.startsWith("//") &&
            url.none { it == '\\' || it.isWhitespace() || it.isISOControl() } &&
            Route.parse(url) != Route.Login
}
