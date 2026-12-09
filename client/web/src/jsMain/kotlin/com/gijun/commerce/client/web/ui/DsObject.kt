package com.gijun.commerce.client.web.ui

fun dsObject(vararg pairs: Pair<String, Any?>): Any {
    val target: dynamic = js("({})")
    pairs.forEach { (key, value) -> if (value != null) target[key] = value }
    return target.unsafeCast<Any>()
}
