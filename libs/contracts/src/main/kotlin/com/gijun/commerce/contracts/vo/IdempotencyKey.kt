package com.gijun.commerce.contracts.vo

@JvmInline
value class IdempotencyKey(
    val value: String,
) {
    init {
        require(PATTERN.matches(value)) { "멱등 키 형식이 아니다: 영문 · 숫자 · 하이픈 · 밑줄 1~64자" }
    }

    override fun toString(): String = value

    private companion object {
        val PATTERN = Regex("^[A-Za-z0-9_-]{1,64}$")
    }
}
