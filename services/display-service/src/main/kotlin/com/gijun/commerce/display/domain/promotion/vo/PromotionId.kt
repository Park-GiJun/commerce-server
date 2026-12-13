package com.gijun.commerce.display.domain.promotion.vo

@JvmInline
value class PromotionId(
    val value: String,
) {
    init {
        require(PATTERN.matches(value)) { "행사 ID 형식이 아니다: $value" }
    }

    override fun toString(): String = value

    private companion object {
        val PATTERN = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")
    }
}
