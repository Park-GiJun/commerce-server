package com.gijun.commerce.shared.infrastructure.config

import com.gijun.commerce.shared.application.port.outbound.ProcessedEventPersistencePort
import com.gijun.commerce.shared.application.port.outbound.TransactionPort
import com.gijun.commerce.shared.infrastructure.metrics.ConnectionPoolMeterBinder
import com.gijun.commerce.shared.infrastructure.persistence.ExposedDatabases
import com.gijun.commerce.shared.infrastructure.persistence.ExposedTransactionAdapter
import com.gijun.commerce.shared.infrastructure.persistence.ReplicaDatabase
import com.gijun.commerce.shared.infrastructure.persistence.outbox.OutboxAppender
import com.gijun.commerce.shared.infrastructure.persistence.processedevent.ProcessedEventPersistenceAdapter
import io.micrometer.core.instrument.binder.MeterBinder
import io.r2dbc.pool.ConnectionPool
import org.jetbrains.exposed.v1.r2dbc.R2dbcDatabase
import org.jetbrains.exposed.v1.r2dbc.transactions.TransactionManager
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@AutoConfiguration
@ConditionalOnProperty(prefix = "commerce.db", name = ["url"])
@EnableConfigurationProperties(CommerceDbProperties::class)
class CommercePersistenceAutoConfiguration {
    @Bean(destroyMethod = "dispose")
    fun commerceConnectionPool(properties: CommerceDbProperties): ConnectionPool =
        ExposedDatabases.pool(properties.url, properties.username, properties.password, properties.poolSize)

    @Bean(destroyMethod = "")
    fun commerceR2dbcDatabase(pool: ConnectionPool): R2dbcDatabase = ExposedDatabases.connect(pool)

    @Bean(destroyMethod = "close")
    fun commerceReplicaDatabase(
        properties: CommerceDbProperties,
        database: R2dbcDatabase,
    ): ReplicaDatabase {
        val url = properties.replicaUrl ?: return ReplicaDatabase.sameAs(database)
        return ReplicaDatabase.connect(
            primary = database,
            url = url,
            username = properties.username,
            password = properties.password,
            poolSize = properties.readPoolSize,
            statementTimeout = properties.readStatementTimeout,
        )
    }

    @Bean
    fun transactionPort(
        database: R2dbcDatabase,
        replica: ReplicaDatabase,
    ): TransactionPort = ExposedTransactionAdapter(database, replica.database)

    @Bean
    fun outboxAppender(): OutboxAppender = OutboxAppender()

    @Bean
    fun processedEventPersistencePort(): ProcessedEventPersistencePort = ProcessedEventPersistenceAdapter()

    @Bean
    fun commerceR2dbcDatabaseUnregister(database: R2dbcDatabase): AutoCloseable =
        AutoCloseable { TransactionManager.closeAndUnregister(database) }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(MeterBinder::class)
    class PoolMetrics {
        @Bean
        fun commerceConnectionPoolMetrics(pool: ConnectionPool): ConnectionPoolMeterBinder = ConnectionPoolMeterBinder(pool, POOL_NAME)

        @Bean
        fun commerceReadConnectionPoolMetrics(replica: ReplicaDatabase): MeterBinder =
            MeterBinder { registry -> replica.pool?.let { ConnectionPoolMeterBinder(it, READ_POOL_NAME).bindTo(registry) } }
    }

    private companion object {
        const val POOL_NAME = "commerce"
        const val READ_POOL_NAME = "commerce-read"
    }
}
