package com.gijun.commerce.user.domain.user

import com.gijun.commerce.user.domain.user.vo.RawPassword
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain

@DisplayName("평문 비밀번호")
class RawPasswordTest :
    FunSpec({
        test("8자면 만들어진다") {
            RawPassword("a".repeat(8)).value shouldBe "a".repeat(8)
        }

        test("8자보다 짧으면 만들 수 없다") {
            shouldThrow<IllegalArgumentException> { RawPassword("a".repeat(7)) }
        }

        test("8바이트를 넘어도 8자보다 짧으면 만들 수 없다") {
            shouldThrow<IllegalArgumentException> { RawPassword("가".repeat(7)) }
        }

        test("영문 72자면 만들어진다") {
            RawPassword("a".repeat(72)).value shouldBe "a".repeat(72)
        }

        test("영문 73자면 만들 수 없다") {
            shouldThrow<IllegalArgumentException> { RawPassword("a".repeat(73)) }
        }

        test("한글 24자면 만들어진다") {
            RawPassword("가".repeat(24)).value shouldBe "가".repeat(24)
        }

        test("한글 25자면 만들 수 없다") {
            shouldThrow<IllegalArgumentException> { RawPassword("가".repeat(25)) }
        }

        test("문자열로 바꾸면 비밀번호가 드러나지 않는다") {
            RawPassword("secret-password").toString() shouldNotContain "secret-password"
        }
    })
