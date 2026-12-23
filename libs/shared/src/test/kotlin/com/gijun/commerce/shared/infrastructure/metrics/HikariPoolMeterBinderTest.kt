package com.gijun.commerce.shared.infrastructure.metrics

import com.gijun.commerce.shared.infrastructure.persistence.ExposedDatabases
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.assertions.nondeterministic.eventually
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.micrometer.core.instrument.simple.SimpleMeterRegistry
import java.time.Duration
import kotlin.time.Duration.Companion.seconds

@DisplayName("커넥션 풀 지표")
class HikariPoolMeterBinderTest :
    FunSpec({
        test("풀 크기와 쓰는 중인 커넥션 수를 풀 이름 태그를 붙여 게이지로 낸다") {
            TestDatabase.withSchema().use { db ->
                ExposedDatabases
                    .pool("commerce", "jdbc:postgresql://${db.address}", db.username, db.password, 7, Duration.ofSeconds(3))
                    .use { pool ->
                        val registry = SimpleMeterRegistry()
                        HikariPoolMeterBinder(pool).bindTo(registry)

                        fun gauge(suffix: String) =
                            registry
                                .find("hikaricp.connections$suffix")
                                .tag("pool", "commerce")
                                .gauge()
                                .shouldNotBeNull()
                                .value()

                        gauge(".max") shouldBe 7.0
                        gauge(".pending") shouldBe 0.0
                        gauge(".active") shouldBe 0.0
                        pool.connection.use { eventually(5.seconds) { gauge(".active") shouldBe 1.0 } }
                    }
            }
        }

        test("지표를 두 번 붙여도 실패하지 않는다") {
            TestDatabase.withSchema().use { db ->
                ExposedDatabases
                    .pool("commerce", "jdbc:postgresql://${db.address}", db.username, db.password, 1, Duration.ofSeconds(3))
                    .use { pool ->
                        HikariPoolMeterBinder(pool).bindTo(SimpleMeterRegistry())
                        HikariPoolMeterBinder(pool).bindTo(SimpleMeterRegistry())
                    }
            }
        }
    })
