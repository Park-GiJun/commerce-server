package com.gijun.commerce.shared.infrastructure.persistence

import io.r2dbc.pool.ConnectionPool
import io.r2dbc.pool.ConnectionPoolConfiguration
import io.r2dbc.spi.ConnectionFactories
import io.r2dbc.spi.ConnectionFactory
import io.r2dbc.spi.ConnectionFactoryOptions
import io.r2dbc.spi.Option
import kotlinx.coroutines.runBlocking
import org.jetbrains.exposed.v1.core.vendors.PostgreSQLDialect
import org.jetbrains.exposed.v1.r2dbc.R2dbcDatabase
import org.jetbrains.exposed.v1.r2dbc.R2dbcDatabaseConfig
import org.jetbrains.exposed.v1.r2dbc.transactions.suspendTransaction

object ExposedDatabases {
    fun pool(
        url: String,
        username: String,
        password: String,
        maxSize: Int,
        sessionOptions: Map<String, String> = emptyMap(),
    ): ConnectionPool {
        val builder =
            ConnectionFactoryOptions
                .parse(url)
                .mutate()
                .option(ConnectionFactoryOptions.USER, username)
                .option(ConnectionFactoryOptions.PASSWORD, password)
        if (sessionOptions.isNotEmpty()) builder.option(SESSION_OPTIONS, sessionOptions)
        val options = builder.build()
        return ConnectionPool(
            ConnectionPoolConfiguration
                .builder(ConnectionFactories.get(options))
                .initialSize(INITIAL_POOL_SIZE)
                .maxSize(maxSize)
                .build(),
        )
    }

    fun connect(
        connectionFactory: ConnectionFactory,
        queryTimeoutSeconds: Int = NO_QUERY_TIMEOUT,
        readOnly: Boolean = false,
    ): R2dbcDatabase =
        R2dbcDatabase
            .connect(
                connectionFactory = connectionFactory,
                databaseConfig =
                    R2dbcDatabaseConfig {
                        explicitDialect = PostgreSQLDialect()
                        defaultMaxAttempts = SINGLE_ATTEMPT
                        defaultQueryTimeout = queryTimeoutSeconds
                    },
            ).also { loadMetadata(it, readOnly) }

    private fun loadMetadata(
        database: R2dbcDatabase,
        readOnly: Boolean,
    ) {
        runBlocking {
            suspendTransaction(db = database, readOnly = readOnly) {
                database.identifierManager
                database.version
            }
        }
    }

    private val SESSION_OPTIONS: Option<Map<String, String>> = Option.valueOf("options")
    private const val INITIAL_POOL_SIZE = 1
    private const val SINGLE_ATTEMPT = 1
    private const val NO_QUERY_TIMEOUT = 0
}
