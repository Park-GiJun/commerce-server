package com.gijun.commerce.contracts.vo

@JvmInline
value class ImageUrl(
    val value: String,
) {
    init {
        require(value.length in 1..MAX_LENGTH) { "이미지 주소는 1~${MAX_LENGTH}자다" }
        require(PREFIXES.any { value.startsWith(it) }) { "이미지 주소는 http:// · https:// 또는 / 로 시작한다" }
        require(value.none { it.isWhitespace() || it.isISOControl() }) { "이미지 주소에 공백 · 제어 문자를 쓸 수 없다" }
    }

    override fun toString(): String = value

    companion object {
        const val MAX_LENGTH = 2_048
        private val PREFIXES = listOf("https://", "http://", "/")
    }
}
