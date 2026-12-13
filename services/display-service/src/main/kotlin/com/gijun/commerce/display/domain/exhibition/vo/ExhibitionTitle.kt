package com.gijun.commerce.display.domain.exhibition.vo

@JvmInline
value class ExhibitionTitle(
    val value: String,
) {
    init {
        require(value == value.trim()) { "기획전 제목의 앞뒤에 공백을 둘 수 없다" }
        require(value.length in 1..MAX_LENGTH) { "기획전 제목은 1~${MAX_LENGTH}자다" }
    }

    override fun toString(): String = value

    companion object {
        const val MAX_LENGTH = 60

        fun of(raw: String): ExhibitionTitle = ExhibitionTitle(raw.trim())
    }
}
