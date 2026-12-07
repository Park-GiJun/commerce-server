package com.gijun.commerce.catalog.domain.category.vo

@JvmInline
value class CategoryName(
    val value: String,
) {
    init {
        require(value == value.trim()) { "분류 이름의 앞뒤에 공백을 둘 수 없다" }
        require(value.length in 1..MAX_LENGTH) { "분류 이름은 1~${MAX_LENGTH}자다" }
    }

    override fun toString(): String = value

    companion object {
        const val MAX_LENGTH = 30

        fun of(raw: String): CategoryName = CategoryName(raw.trim())
    }
}
