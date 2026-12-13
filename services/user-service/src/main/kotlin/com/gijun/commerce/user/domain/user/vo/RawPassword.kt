package com.gijun.commerce.user.domain.user.vo

@JvmInline
value class RawPassword(
    val value: String,
) {
    init {
        require(value.length in MIN_LENGTH..MAX_LENGTH) { "비밀번호는 $MIN_LENGTH~${MAX_LENGTH}자다" }
    }

    override fun toString(): String = MASK

    companion object {
        const val MIN_LENGTH = 8
        const val MAX_LENGTH = 72
        private const val MASK = "RawPassword(***)"
    }
}
