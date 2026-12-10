package com.gijun.commerce.shared.infrastructure.persistence

import com.gijun.commerce.shared.application.port.outbound.TransactionPort
import com.gijun.commerce.shared.infrastructure.config.CommercePersistenceAutoConfiguration
import com.gijun.commerce.shared.infrastructure.metrics.ConnectionPoolMeterBinder
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.micrometer.core.instrument.binder.MeterBinder
import io.micrometer.core.instrument.simple.SimpleMeterRegistry
import io.r2dbc.postgresql.api.PostgresqlException
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.jetbrains.exposed.v1.core.CustomFunction
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.TextColumnType
import org.jetbrains.exposed.v1.core.stringParam
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.select
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.context.ApplicationContext

private object MarkerTable : Table("marker") {
    val origin = varchar("origin", 16)
}

private const val MARKER_SCHEMA = "CREATE TABLE marker (origin VARCHAR(16) NOT NULL)"

private fun setting(name: String) = CustomFunction("current_setting", TextColumnType(), stringParam(name))

private suspend fun origins(): List<String> =
    MarkerTable
        .selectAll()
        .map { it[MarkerTable.origin] }
        .toList()
        .sorted()

private suspend fun settingOf(name: String): String {
    val value = setting(name)
    return MarkerTable
        .select(value)
        .limit(1)
        .map { it[value] }
        .toList()
        .single()
}

private const val READ_ONLY_SQL_TRANSACTION = "25006"

private fun sqlStateOf(failure: Throwable): String =
    generateSequence(failure) { it.cause.takeIf { cause -> cause !== it } }
        .filterIsInstance<PostgresqlException>()
        .firstOrNull()
        ?.errorDetails
        ?.code
        ?: error("PostgreSQL 오류가 아니다: ${failure.stackTraceToString()}")

private suspend fun mark(origin: String) {
    MarkerTable.insert { it[MarkerTable.origin] = origin }
}

@DisplayName("replica 라우팅")
class ReplicaRoutingTest :
    FunSpec({
        fun runner(
            primary: TestDatabase,
            vararg extra: String,
        ) = ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(CommercePersistenceAutoConfiguration::class.java))
            .withPropertyValues(
                "commerce.db.url=r2dbc:postgresql://${primary.address}",
                "commerce.db.username=${primary.username}",
                "commerce.db.password=${primary.password}",
                "commerce.db.pool-size=2",
                *extra,
            )

        fun ApplicationContext.transactions(): TransactionPort = getBean(TransactionPort::class.java)

        test("읽기 주소가 따로 있으면 query 는 replica 로, write · read 는 primary 로 간다") {
            TestDatabase.withSchema(MARKER_SCHEMA).use { primary ->
                TestDatabase.withSchema(MARKER_SCHEMA).use { replica ->
                    primary.transactions.write { mark("primary") }
                    replica.transactions.write { mark("replica") }

                    runner(
                        primary,
                        "commerce.db.read-url=r2dbc:postgresql://${replica.address}",
                        "commerce.db.read-pool-size=1",
                        "commerce.db.read-statement-timeout=2s",
                    ).run { context ->
                        val transactions = context.transactions()
                        runBlocking {
                            transactions.query { origins() } shouldBe listOf("replica")
                            transactions.read { origins() } shouldBe listOf("primary")

                            transactions.write { mark("written") }
                            transactions.read { origins() } shouldBe listOf("primary", "written")
                            transactions.query { origins() } shouldBe listOf("replica")
                        }
                    }
                }
            }
        }

        test("replica 연결은 세션이 읽기 전용이고 statement_timeout 이 걸려 있어 query 안의 쓰기는 실패한다") {
            TestDatabase.withSchema(MARKER_SCHEMA).use { primary ->
                TestDatabase.withSchema(MARKER_SCHEMA).use { replica ->
                    primary.transactions.write { mark("primary") }
                    replica.transactions.write { mark("replica") }

                    runner(
                        primary,
                        "commerce.db.read-url=r2dbc:postgresql://${replica.address}",
                        "commerce.db.read-statement-timeout=2s",
                    ).run { context ->
                        val transactions = context.transactions()
                        runBlocking {
                            transactions.query { settingOf("default_transaction_read_only") } shouldBe "on"
                            transactions.query { settingOf("statement_timeout") } shouldBe "2s"
                            transactions.read { settingOf("statement_timeout") } shouldBe "0"
                            transactions.read { settingOf("default_transaction_read_only") } shouldBe "off"

                            sqlStateOf(shouldThrow<Exception> { transactions.query { mark("leak") } }) shouldBe READ_ONLY_SQL_TRANSACTION
                        }
                        runBlocking { replica.transactions.read { origins() } } shouldBe listOf("replica")
                    }
                }
            }
        }

        test("읽기 주소가 없으면 query 는 primary 를 읽기 전용 트랜잭션으로 읽는다") {
            TestDatabase.withSchema(MARKER_SCHEMA).use { primary ->
                primary.transactions.write { mark("primary") }

                runner(primary).run { context ->
                    val transactions = context.transactions()
                    context.getBean(ReplicaDatabase::class.java).separate shouldBe false
                    runBlocking {
                        transactions.query { origins() } shouldBe listOf("primary")
                        sqlStateOf(shouldThrow<Exception> { transactions.query { mark("leak") } }) shouldBe READ_ONLY_SQL_TRANSACTION
                    }
                }
            }
        }

        test("읽기 주소가 쓰기 주소와 같으면 풀을 하나만 만든다") {
            TestDatabase.withSchema(MARKER_SCHEMA).use { primary ->
                runner(primary, "commerce.db.read-url=r2dbc:postgresql://${primary.address}").run { context ->
                    context.getBean(ReplicaDatabase::class.java).pool.shouldBeNull()
                }
            }
        }

        test("replica 풀이 따로 있으면 commerce-read 이름으로 풀 지표를 낸다") {
            TestDatabase.withSchema(MARKER_SCHEMA).use { primary ->
                TestDatabase.withSchema(MARKER_SCHEMA).use { replica ->
                    runner(
                        primary,
                        "commerce.db.read-url=r2dbc:postgresql://${replica.address}",
                        "commerce.db.read-pool-size=3",
                    ).run { context ->
                        val registry = SimpleMeterRegistry()
                        context.getBeansOfType(MeterBinder::class.java).values.forEach { it.bindTo(registry) }

                        registry
                            .find("${ConnectionPoolMeterBinder.PREFIX}.max.allocated")
                            .tag("name", "commerce-read")
                            .gauge()
                            .shouldNotBeNull()
                            .value() shouldBe 3.0
                    }
                }
            }
        }
    })
