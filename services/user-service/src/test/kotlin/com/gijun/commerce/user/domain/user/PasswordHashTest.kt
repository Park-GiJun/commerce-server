package com.gijun.commerce.user.domain.user

import com.gijun.commerce.user.domain.user.vo.PasswordHash
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain

@DisplayName("비밀번호 해시")
class PasswordHashTest :
    FunSpec({
        test("비어 있으면 만들 수 없다") {
            shouldThrow<IllegalArgumentException> { PasswordHash("") }
            shouldThrow<IllegalArgumentException> { PasswordHash("  ") }
        }

        test("감싼 값은 그대로 꺼낸다") {
            PasswordHash("hashed-value").value shouldBe "hashed-value"
        }

        test("문자열로 바꾸면 해시가 드러나지 않는다") {
            PasswordHash("hashed-value").toString() shouldNotContain "hashed-value"
        }
    })
