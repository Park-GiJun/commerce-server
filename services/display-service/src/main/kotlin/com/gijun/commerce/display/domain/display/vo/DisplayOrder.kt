package com.gijun.commerce.display.domain.display.vo

@JvmInline
value class DisplayOrder(
    val value: Int,
) {
    init {
        require(value in MIN..MAX) { "노출 순서는 $MIN~$MAX 이다: $value" }
    }

    override fun toString(): String = value.toString()

    companion object {
        const val MIN = 0
        const val MAX = 999
        val DEFAULT = DisplayOrder(0)
    }
}
