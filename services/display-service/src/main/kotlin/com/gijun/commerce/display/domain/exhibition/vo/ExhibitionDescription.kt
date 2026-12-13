package com.gijun.commerce.display.domain.exhibition.vo

@JvmInline
value class ExhibitionDescription(
    val value: String,
) {
    init {
        require(value == value.trim()) { "기획전 설명의 앞뒤에 공백을 둘 수 없다" }
        require(value.length <= MAX_LENGTH) { "기획전 설명은 ${MAX_LENGTH}자 이하다" }
    }

    override fun toString(): String = value

    companion object {
        const val MAX_LENGTH = 500

        fun of(raw: String): ExhibitionDescription = ExhibitionDescription(raw.trim())
    }
}
