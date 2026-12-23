package com.gijun.commerce.shared.infrastructure.persistence

import com.gijun.commerce.shared.application.port.outbound.TransactionPort
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

class ExposedTransactionAdapter(
    private val database: Database,
    private val replica: Database = database,
) : TransactionPort {
    override fun <T> write(block: () -> T): T = transaction(db = database, readOnly = false) { block() }

    override fun <T> read(block: () -> T): T = transaction(db = database, readOnly = true) { block() }

    override fun <T> query(block: () -> T): T = transaction(db = replica, readOnly = true) { block() }
}
