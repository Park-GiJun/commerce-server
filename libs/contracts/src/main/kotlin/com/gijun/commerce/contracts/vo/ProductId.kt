package com.gijun.commerce.contracts.vo

@JvmInline
value class ProductId(
    val value: String,
) {
    init {
        require(PATTERN.matches(value)) { "상품 ID 형식이 아니다: $value" }
    }

    override fun toString(): String = value

    private companion object {
        val PATTERN = Regex("^P[0-9]{4,9}$")
    }
}
