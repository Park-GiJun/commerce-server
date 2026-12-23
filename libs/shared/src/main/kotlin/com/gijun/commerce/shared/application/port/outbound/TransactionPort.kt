package com.gijun.commerce.shared.application.port.outbound

interface TransactionPort {
    fun <T> write(block: () -> T): T

    fun <T> read(block: () -> T): T

    fun <T> query(block: () -> T): T
}
