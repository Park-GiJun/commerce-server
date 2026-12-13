package com.gijun.commerce.user.domain.user

import com.gijun.commerce.user.domain.user.vo.Email
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.shouldBe

@DisplayName("이메일")
class EmailTest :
    FunSpec({
        test("앞뒤 공백을 지우고 소문자로 정규화하면 같은 이메일이다") {
            Email.of("  Park@Example.COM ") shouldBe Email("park@example.com")
        }

        test("정규화한 값은 감싼 문자열 그대로 나온다") {
            Email.of("Park@Example.com").toString() shouldBe "park@example.com"
        }

        context("이메일 형식이 아니면 만들 수 없다") {
            withData(
                nameFn = { "\"$it\"" },
                "",
                "park",
                "@example.com",
                "park@",
                "park@@example.com",
                "pa rk@example.com",
                "park@a@b",
            ) { raw ->
                shouldThrow<IllegalArgumentException> { Email.of(raw) }
            }
        }

        test("상한보다 긴 이메일은 만들 수 없다") {
            val domain = "@example.com"
            Email("a".repeat(Email.MAX_LENGTH - domain.length) + domain).value.length shouldBe Email.MAX_LENGTH
            shouldThrow<IllegalArgumentException> { Email("a".repeat(Email.MAX_LENGTH - domain.length + 1) + domain) }
        }

        test("정규화하지 않은 값으로는 직접 만들 수 없다") {
            shouldThrow<IllegalArgumentException> { Email("Park@example.com") }
            shouldThrow<IllegalArgumentException> { Email(" park@example.com") }
        }
    })
