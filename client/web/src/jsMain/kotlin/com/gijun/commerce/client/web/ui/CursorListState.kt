package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.state.Load
import kotlinx.coroutines.CoroutineScope

class CursorPage<T>(
    val items: List<T>,
    val nextCursor: String?,
)

class CursorListState<T>(
    private val keyOf: (T) -> String,
) {
    var load by mutableStateOf<Load<CursorPage<T>>>(Load.Loading)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var busyKeys by mutableStateOf<Set<String>>(emptySet())
        private set

    val items: List<T> get() = (load as? Load.Ready)?.value?.items.orEmpty()

    suspend fun load(fetch: suspend () -> CursorPage<T>) {
        load = Load.of(fetch)
    }

    fun more(
        scope: CoroutineScope,
        fetch: suspend (cursor: String) -> CursorPage<T>,
    ) {
        val cursor = (load as? Load.Ready)?.value?.nextCursor ?: return
        if (loadingMore) return
        loadingMore = true
        scope.attempt {
            try {
                val next = fetch(cursor)
                val shown = (load as? Load.Ready)?.value ?: return@attempt
                val known = shown.items.map(keyOf).toSet()
                load = Load.Ready(CursorPage(shown.items + next.items.filter { keyOf(it) !in known }, next.nextCursor))
            } finally {
                loadingMore = false
            }
        }
    }

    fun put(
        changed: T,
        keep: Boolean = true,
        addNew: Boolean = false,
    ) {
        val shown = (load as? Load.Ready)?.value ?: return
        val key = keyOf(changed)
        val items =
            when {
                shown.items.any { keyOf(it) == key } -> shown.items.mapNotNull { if (keyOf(it) != key) it else changed.takeIf { keep } }
                keep && addNew -> listOf(changed) + shown.items
                else -> shown.items
            }
        load = Load.Ready(CursorPage(items, shown.nextCursor))
    }

    suspend fun busy(
        key: String,
        block: suspend () -> Unit,
    ) {
        if (key in busyKeys) return
        busyKeys = busyKeys + key
        try {
            block()
        } finally {
            busyKeys = busyKeys - key
        }
    }
}

@Composable
fun <T> rememberCursorListState(
    vararg keys: Any?,
    keyOf: (T) -> String,
): CursorListState<T> = remember(*keys) { CursorListState(keyOf) }
