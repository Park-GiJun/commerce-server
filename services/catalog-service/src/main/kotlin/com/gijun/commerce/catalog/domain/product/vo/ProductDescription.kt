package com.gijun.commerce.catalog.domain.product.vo

@JvmInline
value class ProductDescription(
    val value: String,
) {
    init {
        require(value == value.trim()) { "상품 설명의 앞뒤에 공백을 둘 수 없다" }
        require(value.length <= MAX_LENGTH) { "상품 설명은 ${MAX_LENGTH}자 이하다" }
    }

    override fun toString(): String = value

    companion object {
        const val MAX_LENGTH = 1_000

        fun of(raw: String): ProductDescription = ProductDescription(raw.trim())
    }
}
