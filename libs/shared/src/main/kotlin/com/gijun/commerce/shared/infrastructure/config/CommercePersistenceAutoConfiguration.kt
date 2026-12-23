package com.gijun.commerce.shared.infrastructure.config

import com.gijun.commerce.shared.application.port.outbound.ProcessedEventPersistencePort
import com.gijun.commerce.shared.application.port.outbound.TransactionPort
import com.gijun.commerce.shared.infrastructure.metrics.HikariPoolMeterBinder
import com.gijun.commerce.shared.infrastructure.persistence.ExposedDatabases
import com.gijun.commerce.shared.infrastructure.persistence.ExposedTransactionAdapter
import com.gijun.commerce.shared.infrastructure.persistence.ReplicaDatabase
import com.gijun.commerce.shared.infrastructure.persistence.outbox.OutboxAppender
import com.gijun.commerce.shared.infrastructure.persistence.processedevent.ProcessedEventPersistenceAdapter
import com.zaxxer.hikari.HikariDataSource
import io.micrometer.core.instrument.binder.MeterBinder
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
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
    @Bean(destroyMethod = "close")
    fun commerceDataSource(properties: CommerceDbProperties): HikariDataSource =
        ExposedDatabases.pool(
            name = POOL_NAME,
            url = properties.url,
            username = properties.username,
            password = properties.password,
            maxSize = properties.poolSize,
            connectionTimeout = properties.connectionTimeout,
        )

    @Bean(destroyMethod = "")
    fun commerceDatabase(dataSource: HikariDataSource): Database = ExposedDatabases.connect(dataSource)

    @Bean(destroyMethod = "close")
    fun commerceReplicaDatabase(
        properties: CommerceDbProperties,
        database: Database,
    ): ReplicaDatabase {
        val url = properties.replicaUrl ?: return ReplicaDatabase.sameAs(database)
        return ReplicaDatabase.connect(
            primary = database,
            url = url,
            username = properties.username,
            password = properties.password,
            poolSize = properties.readPoolSize,
            connectionTimeout = properties.connectionTimeout,
            statementTimeout = properties.readStatementTimeout,
        )
    }

    @Bean
    fun transactionPort(
        database: Database,
        replica: ReplicaDatabase,
    ): TransactionPort = ExposedTransactionAdapter(database, replica.database)

    @Bean
    fun outboxAppender(): OutboxAppender = OutboxAppender()

    @Bean
    fun processedEventPersistencePort(): ProcessedEventPersistencePort = ProcessedEventPersistenceAdapter()

    @Bean
    fun commerceDatabaseUnregister(database: Database): AutoCloseable = AutoCloseable { TransactionManager.closeAndUnregister(database) }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(MeterBinder::class)
    class PoolMetrics {
        @Bean
        fun commercePoolMetrics(dataSource: HikariDataSource): MeterBinder = HikariPoolMeterBinder(dataSource)

        @Bean
        fun commerceReadPoolMetrics(replica: ReplicaDatabase): MeterBinder =
            MeterBinder { registry -> replica.pool?.let { HikariPoolMeterBinder(it).bindTo(registry) } }
    }

    private companion object {
        const val POOL_NAME = "commerce"
    }
}
