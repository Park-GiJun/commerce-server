package com.gijun.commerce.shared.testing

import com.gijun.commerce.shared.application.port.outbound.TransactionPort
import com.gijun.commerce.shared.infrastructure.persistence.ConstraintViolations
import com.gijun.commerce.shared.infrastructure.persistence.ExposedDatabases
import com.gijun.commerce.shared.infrastructure.persistence.ExposedTransactionAdapter
import com.zaxxer.hikari.HikariDataSource
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.atomic.AtomicInteger
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager

class TestDatabase private constructor(
    private val pool: HikariDataSource,
    val database: Database,
    val address: String,
) : AutoCloseable {
    val username: String = USER
    val password: String = USER
    val transactions: TransactionPort = ExposedTransactionAdapter(database)

    fun violationOf(block: () -> Unit): String? =
        try {
            transactions.write { block() }
            null
        } catch (e: Exception) {
            ConstraintViolations.nameOf(e) ?: throw e
        }

    override fun close() {
        TransactionManager.closeAndUnregister(database)
        pool.close()
    }

    companion object {
        private const val USER = "postgres"
        private const val POOL_SIZE = 4
        private val CONNECTION_TIMEOUT = Duration.ofSeconds(10)
        private val VERSION = Regex("""^V(\d+)__.*\.sql$""")
        private val server: EmbeddedPostgres by lazy { EmbeddedPostgres.builder().start() }
        private val sequence = AtomicInteger()

        fun migrated(service: String): TestDatabase = create(migrationsOf(service))

        fun withSchema(vararg statements: String): TestDatabase = create(statements.toList())

        private fun create(statements: List<String>): TestDatabase {
            val name = "test_${sequence.incrementAndGet()}"
            server.postgresDatabase.connection.use { it.createStatement().execute("CREATE DATABASE $name") }
            server.getDatabase(USER, name).connection.use { connection ->
                statements.forEach { connection.createStatement().execute(it) }
            }
            val address = "localhost:${server.port}/$name"
            val pool = ExposedDatabases.pool(name, "jdbc:postgresql://$address", USER, USER, POOL_SIZE, CONNECTION_TIMEOUT)
            return TestDatabase(pool, ExposedDatabases.connect(pool), address)
        }

        private fun migrationsOf(service: String): List<String> =
            migrationDirectory(service)
                .listDirectoryEntries("V*.sql")
                .filter { VERSION.matches(it.name) }
                .sortedBy { checkNotNull(VERSION.find(it.name)) { "V<번호>__ 형식이 아니다: ${it.name}" }.groupValues[1].toInt() }
                .map { it.readText() }

        private fun migrationDirectory(service: String): Path =
            generateSequence(Path.of("").toAbsolutePath()) { it.parent }
                .map { it.resolve("infra").resolve("db").resolve(service) }
                .firstOrNull { it.isDirectory() }
                ?: error("infra/db/$service 를 찾지 못했다")
    }
}
