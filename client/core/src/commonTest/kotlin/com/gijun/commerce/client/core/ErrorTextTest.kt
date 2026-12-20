package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.text.ErrorText
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain

class ErrorTextTest :
    FunSpec({
        test("서비스가 내는 에러코드는 모두 제 문구가 있다") {
            val framework = setOf(ApiErrorCode.BAD_REQUEST, ApiErrorCode.METHOD_NOT_ALLOWED, ApiErrorCode.INTERNAL_ERROR)

            ApiErrorCode.entries.filterNot { it in framework }.forEach { code ->
                withClue(code.name) { ErrorText.of(code) shouldNotBe ErrorText.UNKNOWN }
            }
            framework.forEach { ErrorText.of(it) shouldBe ErrorText.UNKNOWN }
        }

        test("로그인 실패 · 없는 회원 · 이미 가입한 이메일은 문구로 읽힌다") {
            ErrorText.of(ApiException(ApiErrorCode.LOGIN_FAILED)) shouldBe "이메일 또는 비밀번호가 맞지 않습니다"
            ErrorText.of(ApiException(ApiErrorCode.USER_NOT_FOUND)) shouldBe "회원 정보를 찾을 수 없습니다. 다시 로그인해 주세요"
            ErrorText.of(ApiException(ApiErrorCode.EMAIL_DUPLICATED)) shouldBe "이미 가입한 이메일입니다"
        }

        test("문구의 숫자는 판매 규칙의 값이다") {
            CommerceRules.CART_LINE_LIMIT shouldBe 20
            CommerceRules.IMAGE_FILE_MAX_BYTES shouldBe 2 * 1024 * 1024
            ErrorText.of(ApiErrorCode.CART_LINE_LIMIT) shouldContain "20가지"
            ErrorText.of(ApiErrorCode.IMAGE_TOO_LARGE) shouldContain "2MiB"
        }

        test("에러코드가 없는 404 · 409 · 503 은 status 의 문구로 읽힌다") {
            val notFound = ErrorText.of(ApiException.ofStatus(ApiException.NOT_FOUND))

            notFound shouldNotBe ErrorText.UNKNOWN
            ErrorText.of(ApiErrorCode.NOT_FOUND) shouldBe notFound
            ErrorText.of(ApiException.ofStatus(409)) shouldContain "지금 상태에서는 할 수 없는 일"
            ErrorText.of(ApiException.ofStatus(503)) shouldContain "잠시 뒤 다시 시도"
            ErrorText.ofStatus(500) shouldBe null
            ErrorText.ofStatus(null) shouldBe null
        }
    })
