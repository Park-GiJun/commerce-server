package com.gijun.commerce.contracts.vo

@JvmInline
value class Money(
    val value: Long,
) : Comparable<Money> {
    init {
        require(value >= 0) { "금액은 0 이상이다: $value" }
    }

    operator fun plus(other: Money): Money = Money(Math.addExact(value, other.value))

    override fun compareTo(other: Money): Int = value.compareTo(other.value)

    override fun toString(): String = value.toString()

    companion object {
        val ZERO = Money(0)
    }
}
