package com.gijun.commerce.shared.infrastructure.kafka

import com.gijun.commerce.shared.infrastructure.persistence.ExposedDatabases
import com.gijun.commerce.shared.infrastructure.persistence.ExposedTransactionAdapter
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import java.net.ConnectException
import java.net.ServerSocket
import java.sql.SQLException
import java.sql.SQLTransientConnectionException
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.apache.kafka.common.TopicPartition
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.exceptions.ExposedSQLException
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.jetbrains.exposed.v1.jdbc.update
import org.postgresql.util.PSQLException
import org.postgresql.util.PSQLState

private class SelfCaused : RuntimeException("자기참조") {
    override val cause: Throwable get() = this
}

private object FailureTable : Table("failure_sample") {
    val name = varchar("name", 8)
}

private const val SCHEMA = "CREATE TABLE failure_sample (name VARCHAR(8) NOT NULL, CONSTRAINT uq_failure_sample_name UNIQUE (name))"

private fun lockRow(value: String) {
    FailureTable
        .selectAll()
        .where { FailureTable.name eq value }
        .forUpdate()
        .toList()
}

private fun rename(
    from: String,
    to: String,
) {
    FailureTable.update({ FailureTable.name eq from }) { it[name] = to }
}

private fun unusedPort(): Int = ServerSocket(0).use { it.localPort }

@DisplayName("Kafka 레코드 실패 처리")
class KafkaRecordFailuresTest :
    FunSpec({
        test("DLT 는 원래 토픽 이름 + .DLT 의 같은 파티션이다") {
            val record = ConsumerRecord("order.order.placed.v1", 3, 10L, "k", "v")

            KafkaRecordFailures.deadLetterOf(record) shouldBe TopicPartition("order.order.placed.v1.DLT", 3)
        }

        context("인프라 장애다") {
            listOf(
                "InfrastructureUnavailableException" to InfrastructureUnavailableException("db down"),
                "풀 대기 초과의 SQLTransientConnectionException" to SQLTransientConnectionException("request timed out"),
                "cause 의 SQLTransientConnectionException" to RuntimeException(SQLTransientConnectionException("request timed out")),
                "연결이 끊긴 PSQLException (08006)" to PSQLException("I/O error", PSQLState.CONNECTION_FAILURE),
                "cause 의 연결 거부 PSQLException (08001)" to RuntimeException(PSQLException("refused", PSQLState.CONNECTION_UNABLE_TO_CONNECT)),
                "교착으로 끊긴 SQLException (40P01)" to SQLException("deadlock detected", "40P01"),
                "직렬화에 실패한 SQLException (40001)" to SQLException("could not serialize access", "40001"),
                "cause 의 교착 PSQLException (40P01)" to RuntimeException(PSQLException("deadlock detected", PSQLState.DEADLOCK_DETECTED)),
                "커넥션이 모자란 SQLException (53300)" to SQLException("too many connections", "53300"),
                "서버가 내려가는 SQLException (57P01)" to SQLException("terminating connection", "57P01"),
                "cause 의 ConnectException" to IllegalStateException(ConnectException()),
                "TimeoutException" to TimeoutException(),
            ).forEach { (name, exception) ->
                test(name) { KafkaRecordFailures.isInfrastructure(exception) shouldBe true }
            }
        }

        context("레코드 오류다") {
            listOf(
                "NOT NULL 위반 (23502)" to SQLException("not null", "23502"),
                "UNIQUE 위반 (23505)" to SQLException("unique", "23505"),
                "CHECK 위반 (23514)" to SQLException("check", "23514"),
                "틀린 SQL (42601)" to SQLException("syntax", "42601"),
                "statement_timeout 으로 끊긴 문장 (57014)" to SQLException("canceling statement", "57014"),
                "SQLState 가 없는 SQLException" to SQLException("unknown"),
                "ContractViolationException" to ContractViolationException("bad payload"),
                "IllegalArgumentException" to IllegalArgumentException("bad"),
                "자기참조 cause" to SelfCaused(),
            ).forEach { (name, exception) ->
                test(name) { KafkaRecordFailures.isInfrastructure(exception) shouldBe false }
            }
        }

        context("Exposed 를 거쳐 온 진짜 오류") {
            test("서버가 문장 중에 연결을 끊으면 Exposed 예외에 싸여 와도 인프라 장애다") {
                TestDatabase.withSchema(SCHEMA).use { db ->
                    val failure =
                        shouldThrow<ExposedSQLException> {
                            db.transactions.write {
                                TransactionManager.current().exec("SELECT pg_terminate_backend(pg_backend_pid())")
                            }
                        }

                    KafkaRecordFailures.isInfrastructure(failure) shouldBe true
                }
            }

            test("두 트랜잭션이 서로의 잠금을 기다려 하나가 끊기면(40P01) 인프라 장애다") {
                TestDatabase.withSchema(SCHEMA).use { db ->
                    db.transactions.write { listOf("a", "b").forEach { value -> FailureTable.insert { it[name] = value } } }
                    val bothHoldOne = CyclicBarrier(2)

                    val failures =
                        listOf("a" to "b", "b" to "a")
                            .map { (first, second) ->
                                CompletableFuture.supplyAsync {
                                    runCatching {
                                        db.transactions.write {
                                            lockRow(first)
                                            bothHoldOne.await(10, TimeUnit.SECONDS)
                                            lockRow(second)
                                        }
                                    }.exceptionOrNull()
                                }
                            }.mapNotNull { it.get(30, TimeUnit.SECONDS) }

                    val failure = failures.single().shouldBeInstanceOf<ExposedSQLException>()
                    failure.sqlState shouldBe "40P01"
                    KafkaRecordFailures.isInfrastructure(failure) shouldBe true
                }
            }

            test("읽은 뒤에 다른 트랜잭션이 바꾼 행을 고쳐 직렬화에 실패하면(40001) 인프라 장애다") {
                TestDatabase.withSchema(SCHEMA).use { db ->
                    db.transactions.write { FailureTable.insert { it[name] = "a" } }

                    val failure =
                        shouldThrow<ExposedSQLException> {
                            db.transactions.write {
                                TransactionManager.current().exec("SET TRANSACTION ISOLATION LEVEL REPEATABLE READ")
                                FailureTable.selectAll().toList()
                                CompletableFuture.runAsync { db.transactions.write { rename("a", "b") } }.get(30, TimeUnit.SECONDS)
                                rename("a", "c")
                            }
                        }

                    failure.sqlState shouldBe "40001"
                    KafkaRecordFailures.isInfrastructure(failure) shouldBe true
                }
            }

            test("풀이 모두 쓰이는 중이라 커넥션을 받지 못하면 인프라 장애다") {
                TestDatabase.withSchema(SCHEMA).use { db ->
                    ExposedDatabases
                        .pool("exhausted", "jdbc:postgresql://${db.address}", db.username, db.password, 1, Duration.ofMillis(250))
                        .use { pool ->
                            val database = ExposedDatabases.connect(pool)
                            try {
                                pool.connection.use {
                                    val failure =
                                        shouldThrow<SQLException> {
                                            ExposedTransactionAdapter(database).read { FailureTable.selectAll().toList() }
                                        }

                                    KafkaRecordFailures.isInfrastructure(failure) shouldBe true
                                }
                            } finally {
                                TransactionManager.closeAndUnregister(database)
                            }
                        }
                }
            }

            test("DB 가 떠 있지 않아 연결을 거절당하면 인프라 장애다") {
                val failure =
                    shouldThrow<RuntimeException> {
                        ExposedDatabases.pool(
                            "refused",
                            "jdbc:postgresql://localhost:${unusedPort()}/none",
                            "u",
                            "p",
                            1,
                            Duration.ofMillis(250),
                        )
                    }

                KafkaRecordFailures.isInfrastructure(failure) shouldBe true
            }

            test("UNIQUE 위반은 Exposed 예외에 싸여 와도 레코드 오류다") {
                TestDatabase.withSchema(SCHEMA).use { db ->
                    db.transactions.write { FailureTable.insert { it[name] = "dup" } }

                    val failure =
                        shouldThrow<ExposedSQLException> {
                            db.transactions.write { FailureTable.insert { it[name] = "dup" } }
                        }

                    KafkaRecordFailures.isInfrastructure(failure) shouldBe false
                }
            }
        }
    })
