package com.gijun.commerce.display.domain.promotion.vo

@JvmInline
value class PromotionTitle(
    val value: String,
) {
    init {
        require(value == value.trim()) { "행사 제목의 앞뒤에 공백을 둘 수 없다" }
        require(value.length in 1..MAX_LENGTH) { "행사 제목은 1~${MAX_LENGTH}자다" }
    }

    override fun toString(): String = value

    companion object {
        const val MAX_LENGTH = 60

        fun of(raw: String): PromotionTitle = PromotionTitle(raw.trim())
    }
}
