package com.gijun.commerce.shared.infrastructure.config

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Duration

@DisplayName("DB 설정")
class CommerceDbPropertiesTest :
    FunSpec({
        val primary = "r2dbc:postgresql://postgres-primary:5432/commerce_catalog"
        val replica = "r2dbc:postgresql://postgres-replica:5432/commerce_catalog"

        fun properties(
            readUrl: String? = null,
            poolSize: Int = 5,
        ) = CommerceDbProperties(url = primary, username = "u", password = "p", poolSize = poolSize, readUrl = readUrl)

        test("읽기 주소가 없거나 비었거나(env 가 빈 값이라 스킴만 남은 경우 포함) 쓰기 주소와 같으면 replica 를 따로 두지 않는다") {
            properties(readUrl = null).replicaUrl shouldBe null
            properties(readUrl = "").replicaUrl shouldBe null
            properties(readUrl = "  ").replicaUrl shouldBe null
            properties(readUrl = primary).replicaUrl shouldBe null
            properties(readUrl = "r2dbc:postgresql://").replicaUrl shouldBe null
        }

        test("읽기 주소가 쓰기 주소와 다르면 replica 로 쓴다") {
            properties(readUrl = replica).replicaUrl shouldBe replica
        }

        test("읽기 풀 크기는 따로 주지 않으면 쓰기 풀 크기와 같다") {
            properties(poolSize = 3).readPoolSize shouldBe 3
        }

        test("읽기 주소도 r2dbc:postgresql:// 로 시작해야 한다") {
            shouldThrow<IllegalArgumentException> { properties(readUrl = "jdbc:postgresql://postgres-replica:5432/commerce_catalog") }
        }

        test("읽기 풀 크기는 1 이상, statement timeout 은 1초 이상의 초 단위여야 한다") {
            shouldThrow<IllegalArgumentException> {
                CommerceDbProperties(url = primary, username = "u", password = "p", readPoolSize = 0)
            }
            shouldThrow<IllegalArgumentException> {
                CommerceDbProperties(url = primary, username = "u", password = "p", readStatementTimeout = Duration.ZERO)
            }
            shouldThrow<IllegalArgumentException> {
                CommerceDbProperties(url = primary, username = "u", password = "p", readStatementTimeout = Duration.ofMillis(1500))
            }
        }
    })
