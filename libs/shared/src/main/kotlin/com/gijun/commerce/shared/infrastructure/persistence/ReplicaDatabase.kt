package com.gijun.commerce.shared.infrastructure.persistence

import com.zaxxer.hikari.HikariDataSource
import java.time.Duration
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager

class ReplicaDatabase private constructor(
    val database: Database,
    val pool: HikariDataSource?,
) : AutoCloseable {
    val separate: Boolean get() = pool != null

    override fun close() {
        val own = pool ?: return
        TransactionManager.closeAndUnregister(database)
        own.close()
    }

    companion object {
        const val POOL_NAME = "commerce-read"

        fun sameAs(primary: Database): ReplicaDatabase = ReplicaDatabase(primary, null)

        fun connect(
            primary: Database,
            url: String,
            username: String,
            password: String,
            poolSize: Int,
            connectionTimeout: Duration,
            statementTimeout: Duration,
        ): ReplicaDatabase {
            val pool =
                ExposedDatabases.pool(
                    name = POOL_NAME,
                    url = url,
                    username = username,
                    password = password,
                    maxSize = poolSize,
                    connectionTimeout = connectionTimeout,
                    sessionOptions =
                        mapOf(
                            "default_transaction_read_only" to "on",
                            "statement_timeout" to statementTimeout.toMillis().toString(),
                        ),
                )
            val replica = ExposedDatabases.connect(pool)
            TransactionManager.defaultDatabase = primary
            return ReplicaDatabase(replica, pool)
        }
    }
}
