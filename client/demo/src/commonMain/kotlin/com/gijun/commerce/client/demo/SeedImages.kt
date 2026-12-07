package com.gijun.commerce.client.demo

internal object SeedImages {
    private const val DIRECTORY = "/images/products/"
    private const val EXTENSION = ".svg"

    private val BY_LEAF =
        mapOf(
            "사과 · 배" to "fruit",
            "감귤" to "fruit",
            "커피" to "drink",
            "차" to "drink",
            "조리 도구" to "kitchen",
            "식기" to "kitchen",
            "수건" to "bath",
            "키보드" to "computer",
            "마우스" to "computer",
            "이어폰" to "audio",
            "선물 세트" to "gift",
        )

    fun of(leafName: String): String? = BY_LEAF[leafName]?.let { DIRECTORY + it + EXTENSION }
}
