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
        test("길이가 상한 · 하한 안이면 만들어진다") {
            RawPassword("a".repeat(RawPassword.MIN_LENGTH)).value.length shouldBe RawPassword.MIN_LENGTH
            RawPassword("a".repeat(RawPassword.MAX_LENGTH)).value.length shouldBe RawPassword.MAX_LENGTH
        }

        test("하한보다 짧거나 상한보다 길면 만들 수 없다") {
            shouldThrow<IllegalArgumentException> { RawPassword("a".repeat(RawPassword.MIN_LENGTH - 1)) }
            shouldThrow<IllegalArgumentException> { RawPassword("a".repeat(RawPassword.MAX_LENGTH + 1)) }
        }

        test("문자열로 바꾸면 비밀번호가 드러나지 않는다") {
            RawPassword("secret-password").toString() shouldNotContain "secret-password"
        }
    })
