package com.gijun.commerce.client.core.nav

import com.gijun.commerce.client.contract.ApiQuery
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.ProductSort

data class ListParams(
    val q: String? = null,
    val sort: ProductSort = ProductSort.DEFAULT,
) {
    fun toSearch(): String {
        val pairs =
            listOfNotNull(
                q?.let { ApiQuery.Q to it },
                sort.takeIf { it != ProductSort.DEFAULT }?.let { ApiQuery.SORT to it.name },
            )
        if (pairs.isEmpty()) return ""
        return pairs.joinToString("&", prefix = "?") { (name, value) -> name + "=" + PercentCodec.encode(value) }
    }

    companion object {
        fun of(
            q: String?,
            sort: ProductSort = ProductSort.DEFAULT,
        ): ListParams = ListParams(q?.trim()?.take(CommerceRules.SEARCH_QUERY_MAX_LENGTH)?.trim()?.ifEmpty { null }, sort)

        fun parse(search: String): ListParams {
            val values = PercentCodec.query(search)
            return of(values[ApiQuery.Q], ProductSort.of(values[ApiQuery.SORT]) ?: ProductSort.DEFAULT)
        }
    }
}

object PercentCodec {
    private const val HEX = "0123456789ABCDEF"
    private const val UNRESERVED = "-._~"
    private const val RADIX = 16
    private const val BYTE_MASK = 0xFF
    private const val HIGH_SHIFT = 4
    private const val LOW_MASK = 0x0F
    private const val ESCAPE_LENGTH = 2

    fun query(search: String): Map<String, String> =
        search
            .removePrefix("?")
            .split('&')
            .filter { it.contains('=') }
            .associate { it.substringBefore('=') to decode(it.substringAfter('=')) }

    fun encode(value: String): String =
        buildString {
            value.encodeToByteArray().forEach { byte ->
                val code = byte.toInt() and BYTE_MASK
                val char = code.toChar()
                if (char in 'a'..'z' || char in 'A'..'Z' || char in '0'..'9' || char in UNRESERVED) {
                    append(char)
                } else {
                    append('%').append(HEX[code shr HIGH_SHIFT]).append(HEX[code and LOW_MASK])
                }
            }
        }

    fun decode(value: String): String {
        val bytes = ArrayList<Byte>(value.length)
        var index = 0
        while (index < value.length) {
            val char = value[index]
            val escaped =
                if (char == '%' && index + ESCAPE_LENGTH < value.length) {
                    value.substring(index + 1, index + 1 + ESCAPE_LENGTH).toIntOrNull(RADIX)
                } else {
                    null
                }
            when {
                escaped != null -> {
                    bytes += escaped.toByte()
                    index += ESCAPE_LENGTH + 1
                }
                char == '+' -> {
                    bytes += ' '.code.toByte()
                    index++
                }
                else -> {
                    char.toString().encodeToByteArray().forEach { bytes += it }
                    index++
                }
            }
        }
        return bytes.toByteArray().decodeToString()
    }
}
