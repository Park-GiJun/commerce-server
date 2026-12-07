package com.gijun.commerce.catalog.domain.product.vo

@JvmInline
value class ProductName(
    val value: String,
) {
    init {
        require(value == value.trim()) { "상품 이름의 앞뒤에 공백을 둘 수 없다" }
        require(value.length in 1..MAX_LENGTH) { "상품 이름은 1~${MAX_LENGTH}자다" }
    }

    override fun toString(): String = value

    companion object {
        const val MAX_LENGTH = 100

        fun of(raw: String): ProductName = ProductName(raw.trim())
    }
}
