package com.gijun.commerce.client.core.nav

object LoginReturn {
    const val NEXT = "next"

    fun loginUrl(from: String): String = withNext(Route.LOGIN_URL, from)

    fun loginUrlKeeping(search: String): String = withNext(Route.LOGIN_URL, kept(search))

    fun signupUrlKeeping(search: String): String = withNext(Route.SIGNUP_URL, kept(search))

    fun next(search: String): String = kept(search) ?: Route.MAIN_URL

    private fun kept(search: String): String? = PercentCodec.query(search)[NEXT]?.takeIf { isReturnable(it) }

    private fun withNext(
        url: String,
        next: String?,
    ): String = if (next != null && isReturnable(next)) url + "?" + NEXT + "=" + PercentCodec.encode(next) else url

    private fun isReturnable(url: String): Boolean =
        url.startsWith("/") &&
            !url.startsWith("//") &&
            url.none { it == '\\' || it.isWhitespace() || it.isISOControl() } &&
            Route.parse(url) !in listOf(Route.Login, Route.Signup)
}
