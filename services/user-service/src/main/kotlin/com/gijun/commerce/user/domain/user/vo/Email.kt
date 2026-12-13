package com.gijun.commerce.user.domain.user.vo

@JvmInline
value class Email(
    val value: String,
) {
    init {
        require(value.none { it.isWhitespace() }) { "이메일에 공백을 둘 수 없다" }
        require(value == value.lowercase()) { "이메일은 소문자로 정규화한 값이다" }
        val at = value.indexOf(SEPARATOR)
        require(at > 0 && at < value.length - 1 && at == value.lastIndexOf(SEPARATOR)) { "이메일 형식이 아니다" }
    }

    override fun toString(): String = value

    companion object {
        private const val SEPARATOR = '@'

        fun of(raw: String): Email = Email(raw.trim().lowercase())
    }
}
