package com.gijun.commerce.catalog.domain.product.vo

@JvmInline
value class SearchKeyword(
    val value: String,
) {
    init {
        require(value == value.trim()) { "검색어의 앞뒤에 공백을 둘 수 없다" }
        require(value.length in 1..MAX_LENGTH) { "검색어는 1~${MAX_LENGTH}자다" }
    }

    override fun toString(): String = value

    companion object {
        const val MAX_LENGTH = 50

        fun ofOrNull(raw: String?): SearchKeyword? = raw?.trim()?.takeIf { it.isNotEmpty() }?.let(::SearchKeyword)
    }
}
