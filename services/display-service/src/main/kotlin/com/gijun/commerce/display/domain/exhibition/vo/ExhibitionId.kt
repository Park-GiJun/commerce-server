package com.gijun.commerce.display.domain.exhibition.vo

@JvmInline
value class ExhibitionId(
    val value: String,
) {
    init {
        require(PATTERN.matches(value)) { "기획전 ID 형식이 아니다: $value" }
    }

    override fun toString(): String = value

    private companion object {
        val PATTERN = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")
    }
}
