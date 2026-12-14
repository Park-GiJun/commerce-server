package com.gijun.commerce.contracts.vo

@JvmInline
value class Quantity(
    val value: Long,
) : Comparable<Quantity> {
    init {
        require(value >= 0) { "수량은 0 이상이다: $value" }
    }

    operator fun plus(other: Quantity): Quantity = Quantity(Math.addExact(value, other.value))

    override fun compareTo(other: Quantity): Int = value.compareTo(other.value)

    override fun toString(): String = value.toString()

    companion object {
        val ZERO = Quantity(0)
    }
}
