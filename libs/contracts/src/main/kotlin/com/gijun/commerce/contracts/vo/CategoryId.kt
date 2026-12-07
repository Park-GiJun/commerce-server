package com.gijun.commerce.contracts.vo

@JvmInline
value class CategoryId(
    val value: String,
) {
    init {
        require(PATTERN.matches(value)) { "분류 ID 형식이 아니다: $value" }
    }

    override fun toString(): String = value

    private companion object {
        val PATTERN = Regex("^C[0-9]{4,9}$")
    }
}
