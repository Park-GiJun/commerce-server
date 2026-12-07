package com.gijun.commerce.client.core.model

object ExactMath {
    fun add(
        left: Long,
        right: Long,
    ): Long {
        val sum = left + right
        if (((left xor sum) and (right xor sum)) < 0) throw ArithmeticException("덧셈이 Long 범위를 넘었습니다")
        return sum
    }

    fun multiply(
        left: Long,
        right: Long,
    ): Long {
        if (left == 0L || right == 0L) return 0L
        val product = left * right
        val wrapped = (left == -1L && right == Long.MIN_VALUE) || (right == -1L && left == Long.MIN_VALUE)
        if (wrapped || product / right != left) throw ArithmeticException("곱셈이 Long 범위를 넘었습니다")
        return product
    }
}
