package com.gijun.commerce.shared.infrastructure.persistence

import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Instant
import java.util.concurrent.atomic.AtomicInteger
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.exceptions.ExposedSQLException
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll

private object SampleTable : Table("sample") {
    val name = varchar("name", 32)
    val occurredAt = instant("occurred_at")

    override val primaryKey = PrimaryKey(name)
}

private const val SCHEMA =
    "CREATE TABLE sample (name VARCHAR(32) NOT NULL, occurred_at TIMESTAMPTZ NOT NULL, CONSTRAINT uq_sample_name UNIQUE (name))"

@DisplayName("Exposed 트랜잭션")
class ExposedPersistenceTest :
    FunSpec({
        test("write 블록이 예외로 끝나면 블록은 한 번만 실행되고 롤백된다") {
            TestDatabase.withSchema(SCHEMA).use { db ->
                val attempts = AtomicInteger()

                shouldThrow<IllegalStateException> {
                    db.transactions.write {
                        attempts.incrementAndGet()
                        SampleTable.insert {
                            it[name] = "a"
                            it[occurredAt] = Instant.EPOCH
                        }
                        error("도메인 실패")
                    }
                }

                attempts.get() shouldBe 1
                db.transactions.read { SampleTable.selectAll().toList().size } shouldBe 0
            }
        }

        test("기동 뒤 첫 read 부터 읽기 전용 트랜잭션이라 쓰기가 거부된다") {
            TestDatabase.withSchema(SCHEMA).use { db ->
                val failure =
                    shouldThrow<ExposedSQLException> {
                        db.transactions.read {
                            SampleTable.insert {
                                it[name] = "leak"
                                it[occurredAt] = Instant.EPOCH
                            }
                        }
                    }

                failure.sqlState shouldBe "25006"
                db.transactions.write { SampleTable.selectAll().toList().size } shouldBe 0
            }
        }

        test("read 로 쓴 커넥션을 돌려받아도 write 는 쓸 수 있다") {
            TestDatabase.withSchema(SCHEMA).use { db ->
                repeat(8) { round ->
                    db.transactions.read { SampleTable.selectAll().toList().size } shouldBe round
                    db.transactions.write {
                        SampleTable.insert {
                            it[name] = "row-$round"
                            it[occurredAt] = Instant.EPOCH
                        }
                    }
                }
            }
        }

        test("중첩된 write 는 바깥 트랜잭션에 합류해서 바깥이 실패하면 함께 롤백된다") {
            TestDatabase.withSchema(SCHEMA).use { db ->
                shouldThrow<IllegalStateException> {
                    db.transactions.write {
                        db.transactions.write {
                            SampleTable.insert {
                                it[name] = "inner"
                                it[occurredAt] = Instant.EPOCH
                            }
                        }
                        error("바깥 실패")
                    }
                }

                db.transactions.read { SampleTable.selectAll().toList().size } shouldBe 0
            }
        }

        test("instant 컬럼은 TIMESTAMPTZ 를 Instant 로 그대로 왕복한다") {
            TestDatabase.withSchema(SCHEMA).use { db ->
                val at = Instant.parse("2026-10-18T03:00:00.123456Z")
                db.transactions.write {
                    SampleTable.insert {
                        it[name] = "t"
                        it[occurredAt] = at
                    }
                }

                db.transactions.read { SampleTable.selectAll().single()[SampleTable.occurredAt] } shouldBe at
            }
        }

        test("UNIQUE 위반은 메시지가 아니라 제약 이름으로 판별한다") {
            TestDatabase.withSchema(SCHEMA).use { db ->
                val insertSame: () -> Unit = {
                    db.transactions.write {
                        SampleTable.insert {
                            it[name] = "dup"
                            it[occurredAt] = Instant.EPOCH
                        }
                    }
                }
                insertSame()

                val failure = shouldThrow<Exception> { insertSame() }

                ConstraintViolations.nameOf(failure) shouldBe "uq_sample_name"
                ConstraintViolations.nameOf(IllegalStateException("제약과 무관")) shouldBe null
            }
        }
    })
