package com.gijun.commerce.client.core.rule

class TallyPage<T>(
    val items: List<T>,
    val nextCursor: String?,
)

data class Tally<T>(
    val found: List<T>,
    val seen: Int,
    val partial: Boolean,
) {
    val count: Int get() = found.size

    companion object {
        suspend fun <T> of(
            maxPages: Int,
            matches: suspend (T) -> Boolean = { true },
            page: suspend (cursor: String?) -> TallyPage<T>,
        ): Tally<T> {
            val found = mutableListOf<T>()
            var seen = 0
            var cursor: String? = null
            repeat(maxPages) {
                val loaded = page(cursor)
                found += loaded.items.filter { matches(it) }
                seen += loaded.items.size
                cursor = loaded.nextCursor ?: return Tally(found, seen, partial = false)
            }
            return Tally(found, seen, partial = true)
        }
    }
}
