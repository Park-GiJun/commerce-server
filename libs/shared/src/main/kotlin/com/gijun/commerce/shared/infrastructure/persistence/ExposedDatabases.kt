package com.gijun.commerce.shared.infrastructure.persistence

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import java.time.Duration
import javax.sql.DataSource
import org.jetbrains.exposed.v1.core.DatabaseConfig
import org.jetbrains.exposed.v1.core.vendors.PostgreSQLDialect
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object ExposedDatabases {
    fun pool(
        name: String,
        url: String,
        username: String,
        password: String,
        maxSize: Int,
        connectionTimeout: Duration,
        sessionOptions: Map<String, String> = emptyMap(),
    ): HikariDataSource {
        val config = HikariConfig()
        config.poolName = name
        config.driverClassName = DRIVER
        config.jdbcUrl = url
        config.username = username
        config.password = password
        config.maximumPoolSize = maxSize
        config.minimumIdle = MINIMUM_IDLE
        config.connectionTimeout = connectionTimeout.toMillis()
        if (sessionOptions.isNotEmpty()) {
            config.addDataSourceProperty(SESSION_OPTIONS, sessionOptions.entries.joinToString(" ") { (key, value) -> "-c $key=$value" })
        }
        return HikariDataSource(config)
    }

    fun connect(dataSource: DataSource): Database =
        Database
            .connect(
                datasource = dataSource,
                databaseConfig =
                    DatabaseConfig {
                        explicitDialect = PostgreSQLDialect()
                        defaultMaxAttempts = SINGLE_ATTEMPT
                    },
            ).also(::loadMetadata)

    private fun loadMetadata(database: Database) {
        transaction(db = database) {
            database.identifierManager
            database.version
        }
    }

    private const val DRIVER = "org.postgresql.Driver"
    private const val SESSION_OPTIONS = "options"
    private const val MINIMUM_IDLE = 1
    private const val SINGLE_ATTEMPT = 1
}
