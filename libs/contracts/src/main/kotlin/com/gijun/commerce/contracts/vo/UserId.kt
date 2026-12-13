package com.gijun.commerce.contracts.vo

@JvmInline
value class UserId(
    val value: String,
) {
    init {
        require(PATTERN.matches(value)) { "회원 ID 형식이 아니다: $value" }
    }

    override fun toString(): String = value

    private companion object {
        val PATTERN = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
    }
}
