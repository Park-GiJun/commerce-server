package com.gijun.commerce.user.domain.user

import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.user.domain.user.enums.UserRole
import com.gijun.commerce.user.domain.user.model.UserModel
import com.gijun.commerce.user.domain.user.vo.Email
import com.gijun.commerce.user.domain.user.vo.PasswordHash
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import java.time.Instant

@DisplayName("회원 모델")
class UserModelTest :
    FunSpec({
        val signedUpAt = Instant.parse("2026-12-13T00:00:00Z")
        val userId = UserId("11111111-1111-4111-8111-111111111111")
        val adminEmails = setOf(Email("admin@example.com"))

        fun signUp(email: String) =
            UserModel.signUp(
                userId = userId,
                email = Email.of(email),
                passwordHash = PasswordHash("hashed-value"),
                adminEmails = adminEmails,
                signedUpAt = signedUpAt,
            )

        test("가입하면 만든 행위자 · 고친 행위자가 회원 자신이고 고친 시각이 만든 시각과 같다") {
            val user = signUp("park@example.com")

            user.createdAt shouldBe signedUpAt
            user.createdBy shouldBe userId
            user.updatedAt shouldBe signedUpAt
            user.updatedBy shouldBe userId
        }

        test("관리자 이메일이 아닌 이메일로 가입하면 역할이 USER다") {
            val user = signUp("park@example.com")

            user.role shouldBe UserRole.USER
            user.isAdmin shouldBe false
            user.scopes shouldBe listOf(UserRole.USER)
        }

        test("관리자 이메일로 가입하면 역할이 ADMIN이고 scope는 USER와 ADMIN이다") {
            val user = signUp("Admin@Example.com")

            user.role shouldBe UserRole.ADMIN
            user.isAdmin shouldBe true
            user.scopes shouldBe listOf(UserRole.USER, UserRole.ADMIN)
        }

        test("고친 시각이 만든 시각보다 이른 회원은 만들 수 없다") {
            shouldThrow<IllegalArgumentException> { signUp("park@example.com").copy(updatedAt = signedUpAt.minusSeconds(1)) }
        }

        test("문자열로 바꾸면 비밀번호 해시가 드러나지 않는다") {
            signUp("park@example.com").toString() shouldNotContain "hashed-value"
        }
    })
