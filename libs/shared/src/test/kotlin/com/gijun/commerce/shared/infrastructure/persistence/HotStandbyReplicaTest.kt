package com.gijun.commerce.shared.infrastructure.persistence

import com.gijun.commerce.shared.application.port.outbound.TransactionPort
import com.gijun.commerce.shared.infrastructure.config.CommercePersistenceAutoConfiguration
import io.kotest.assertions.nondeterministic.eventually
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.r2dbc.postgresql.api.PostgresqlException
import java.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.testcontainers.DockerClientFactory
import org.testcontainers.containers.GenericContainer
import org.testcontainers.containers.Network
import org.testcontainers.containers.wait.strategy.Wait

private object StandbyMarkerTable : Table("marker") {
    val origin = varchar("origin", 16)
}

private const val IMAGE = "postgres:18"
private const val PASSWORD = "postgres"
private const val PORT = 5432

private fun primaryContainer(network: Network): GenericContainer<*> =
    GenericContainer(IMAGE)
        .withNetwork(network)
        .withNetworkAliases("primary")
        .withEnv("POSTGRES_PASSWORD", PASSWORD)
        .withCommand("postgres", "-c", "wal_level=replica", "-c", "max_wal_senders=4")
        .withExposedPorts(PORT)
        .waitingFor(Wait.forLogMessage(".*database system is ready to accept connections.*", 2))
        .withStartupTimeout(Duration.ofMinutes(2))

private fun standbyContainer(network: Network): GenericContainer<*> =
    GenericContainer(IMAGE)
        .withNetwork(network)
        .withEnv("PGPASSWORD", PASSWORD)
        .withCreateContainerCmdModifier { it.withUser("postgres") }
        .withCommand(
            "bash",
            "-c",
            "rm -rf \"\$PGDATA\" && pg_basebackup -h primary -U postgres -D \"\$PGDATA\" -R -X stream && chmod 700 \"\$PGDATA\" && exec postgres -c hot_standby=on",
        ).withExposedPorts(PORT)
        .waitingFor(Wait.forLogMessage(".*ready to accept read-only connections.*", 1))
        .withStartupTimeout(Duration.ofMinutes(2))

private fun GenericContainer<*>.address(database: String) = "$host:${getMappedPort(PORT)}/$database"

private suspend fun origins(): List<String> =
    StandbyMarkerTable
        .selectAll()
        .map { it[StandbyMarkerTable.origin] }
        .toList()
        .sorted()

private fun sqlStateOf(failure: Throwable): String? =
    generateSequence(failure) { it.cause.takeIf { cause -> cause !== it } }
        .filterIsInstance<PostgresqlException>()
        .firstOrNull()
        ?.errorDetails
        ?.code

@DisplayName("hot standby replica")
class HotStandbyReplicaTest :
    FunSpec({
        val dockerAvailable = runCatching { DockerClientFactory.instance().isDockerAvailable }.getOrDefault(false)

        test("진짜 hot standby 에 query 풀을 붙여도 기동하고, 조회는 standby 에서 읽고 쓰기는 거부된다")
            .config(enabledIf = { dockerAvailable }) {
                Network.newNetwork().use { network ->
                    primaryContainer(network).use { primary ->
                        primary.start()
                        primary
                            .execInContainer(
                                "bash",
                                "-c",
                                "echo 'host replication all all scram-sha-256' >> \"\$PGDATA/pg_hba.conf\" && " +
                                    "psql -U postgres -c 'SELECT pg_reload_conf()' && " +
                                    "psql -U postgres -c 'CREATE DATABASE commerce_sample' && " +
                                    "psql -U postgres -d commerce_sample -c \"CREATE TABLE marker (origin VARCHAR(16) NOT NULL); INSERT INTO marker VALUES ('seed')\"",
                            ).exitCode shouldBe 0

                        standbyContainer(network).use { standby ->
                            standby.start()

                            ApplicationContextRunner()
                                .withConfiguration(AutoConfigurations.of(CommercePersistenceAutoConfiguration::class.java))
                                .withPropertyValues(
                                    "commerce.db.url=r2dbc:postgresql://${primary.address("commerce_sample")}",
                                    "commerce.db.read-url=r2dbc:postgresql://${standby.address("commerce_sample")}",
                                    "commerce.db.username=postgres",
                                    "commerce.db.password=$PASSWORD",
                                    "commerce.db.pool-size=2",
                                    "commerce.db.read-pool-size=2",
                                ).run { context ->
                                    context.startupFailure shouldBe null
                                    context.getBean(ReplicaDatabase::class.java).separate shouldBe true
                                    val transactions = context.getBean(TransactionPort::class.java)

                                    runBlocking {
                                        transactions.query { origins() } shouldBe listOf("seed")

                                        transactions.write { StandbyMarkerTable.insert { it[origin] = "written" } }
                                        transactions.read { origins() } shouldBe listOf("seed", "written")
                                        eventually(10.seconds) { transactions.query { origins() } shouldBe listOf("seed", "written") }

                                        val failure =
                                            shouldThrow<Exception> {
                                                transactions.query {
                                                    StandbyMarkerTable.insert {
                                                        it[origin] =
                                                            "leak"
                                                    }
                                                }
                                            }
                                        sqlStateOf(failure) shouldBe READ_ONLY_SQL_TRANSACTION
                                    }
                                }
                        }
                    }
                }
            }
    }) {
    private companion object {
        const val READ_ONLY_SQL_TRANSACTION = "25006"
    }
}
