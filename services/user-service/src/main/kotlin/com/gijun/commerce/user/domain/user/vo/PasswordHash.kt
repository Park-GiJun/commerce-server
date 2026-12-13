package com.gijun.commerce.user.domain.user.vo

@JvmInline
value class PasswordHash(
    val value: String,
) {
    init {
        require(value.isNotBlank()) { "비밀번호 해시는 비어 있을 수 없다" }
    }

    override fun toString(): String = MASK

    private companion object {
        const val MASK = "PasswordHash(***)"
    }
}
