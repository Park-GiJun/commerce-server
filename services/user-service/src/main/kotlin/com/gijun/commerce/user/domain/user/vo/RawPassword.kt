package com.gijun.commerce.user.domain.user.vo

@JvmInline
value class RawPassword(
    val value: String,
) {
    init {
        require(value.length >= MIN_LENGTH) { "비밀번호는 ${MIN_LENGTH}자 이상이다" }
        require(value.toByteArray().size <= MAX_BYTES) { "비밀번호는 UTF-8로 ${MAX_BYTES}바이트 이하다" }
    }

    override fun toString(): String = MASK

    companion object {
        const val MIN_LENGTH = 8
        const val MAX_BYTES = 72
        private const val MASK = "RawPassword(***)"
    }
}
