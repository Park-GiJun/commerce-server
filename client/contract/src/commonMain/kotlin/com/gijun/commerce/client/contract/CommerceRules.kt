package com.gijun.commerce.client.contract

object CommerceRules {
    const val CART_QUANTITY_MIN = 1L
    const val CART_QUANTITY_MAX = 99L
    const val CART_LINE_LIMIT = 20
    const val FREE_SHIPPING_THRESHOLD = 50_000L
    const val SHIPPING_FEE = 3_000L
    const val ORDER_AMOUNT_LIMIT = 100_000_000_000L
    const val PAYMENT_WINDOW_MINUTES = 30L
    const val EXPIRY_GRACE_MINUTES = 5L
    const val CARD_NUMBER_LENGTH = 16
    const val CARD_LAST_DIGITS = 4
    const val CARD_SUFFIX_INSUFFICIENT_FUNDS = "0000"
    const val CARD_SUFFIX_CARD_EXPIRED = "9999"
    const val CATEGORY_MAX_DEPTH = 3

    private val PRODUCT_ID = Regex("^P[0-9]{4,9}$")
    private val CATEGORY_ID = Regex("^C[0-9]{4,9}$")

    fun isProductId(value: String): Boolean = PRODUCT_ID.matches(value)

    fun isCategoryId(value: String): Boolean = CATEGORY_ID.matches(value)
}
