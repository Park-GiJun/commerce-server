package com.gijun.commerce.contracts.vo

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

@DisplayName("회원 ID")
class UserIdTest :
    FunSpec({
        test("UUID 형식이면 받고 감싼 값은 그대로다") {
            listOf(
                "3f2b8c1e-9d4a-4e7b-8a6f-0c1d2e3f4a5b",
                "3F2B8C1E-9D4A-4E7B-8A6F-0C1D2E3F4A5B",
                "00000000-0000-0000-0000-000000000000",
            ).forEach {
                UserId(it).value shouldBe it
                UserId(it).toString() shouldBe it
            }
        }

        test("UUID 형식이 아니면 받지 않는다") {
            listOf(
                "",
                "user-1",
                "3f2b8c1e9d4a4e7b8a6f0c1d2e3f4a5b",
                "3f2b8c1e-9d4a-4e7b-8a6f-0c1d2e3f4a5",
                "3f2b8c1e-9d4a-4e7b-8a6f-0c1d2e3f4a5bc",
                "3f2b8c1g-9d4a-4e7b-8a6f-0c1d2e3f4a5b",
                " 3f2b8c1e-9d4a-4e7b-8a6f-0c1d2e3f4a5b",
                "3f2b8c1e-9d4a-4e7b-8a6f-0c1d2e3f4a5b\n",
                "{3f2b8c1e-9d4a-4e7b-8a6f-0c1d2e3f4a5b}",
            ).forEach {
                shouldThrow<IllegalArgumentException> { UserId(it) }
            }
        }
    })
