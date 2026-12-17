package com.gijun.commerce.client.core.state

data class Listed<out K, out T>(
    val key: K,
    val value: T,
)

fun <K, T> Load<T>.listed(
    key: K,
    last: Listed<K, T>?,
): Listed<K, T>? =
    when (this) {
        is Load.Loading -> last
        is Load.Failed -> null
        is Load.Ready -> Listed(key, value)
    }
