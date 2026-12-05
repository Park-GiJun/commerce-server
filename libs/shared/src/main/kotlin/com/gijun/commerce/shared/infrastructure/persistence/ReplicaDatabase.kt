package com.gijun.commerce.shared.infrastructure.persistence

import io.r2dbc.pool.ConnectionPool
import java.time.Duration
import org.jetbrains.exposed.v1.r2dbc.R2dbcDatabase
import org.jetbrains.exposed.v1.r2dbc.transactions.TransactionManager

class ReplicaDatabase private constructor(
    val database: R2dbcDatabase,
    val pool: ConnectionPool?,
) : AutoCloseable {
    val separate: Boolean get() = pool != null

    override fun close() {
        val own = pool ?: return
        TransactionManager.closeAndUnregister(database)
        own.dispose()
    }

    companion object {
        fun sameAs(primary: R2dbcDatabase): ReplicaDatabase = ReplicaDatabase(primary, null)

        fun connect(
            primary: R2dbcDatabase,
            url: String,
            username: String,
            password: String,
            poolSize: Int,
            statementTimeout: Duration,
        ): ReplicaDatabase {
            val pool = ExposedDatabases.pool(url, username, password, poolSize, READ_ONLY_SESSION)
            val replica = ExposedDatabases.connect(pool, Math.toIntExact(statementTimeout.toSeconds()), readOnly = true)
            TransactionManager.defaultDatabase = primary
            return ReplicaDatabase(replica, pool)
        }

        private val READ_ONLY_SESSION = mapOf("default_transaction_read_only" to "on")
    }
}
