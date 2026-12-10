package com.gijun.commerce.contracts.vo

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

@DisplayName("카탈로그 값 타입")
class CatalogValueTest :
    FunSpec({
        test("ProductId 는 P 와 숫자 4~9자리만 받는다") {
            listOf("P0001", "P123456789").forEach { ProductId(it).value shouldBe it }
            listOf("P001", "P1234567890", "p0001", "C0001", "P00A1", "", " P0001").forEach {
                shouldThrow<IllegalArgumentException> { ProductId(it) }
            }
        }

        test("CategoryId 는 C 와 숫자 4~9자리만 받는다") {
            listOf("C0001", "C123456789").forEach { CategoryId(it).value shouldBe it }
            listOf("C001", "C1234567890", "c0001", "P0001", "C00A1", "").forEach {
                shouldThrow<IllegalArgumentException> { CategoryId(it) }
            }
        }

        test("ImageUrl 은 절대 URL 과 / 로 시작하는 경로를 받는다") {
            listOf("https://cdn.example.com/a.webp", "http://localhost/a.png", "/images/products/a.webp").forEach {
                ImageUrl(it).value shouldBe it
            }
        }

        test("ImageUrl 은 다른 꼴 · 공백 · 제어 문자 · 2,048자 초과를 받지 않는다") {
            val tooLong = "/" + "a".repeat(ImageUrl.MAX_LENGTH)
            listOf("", "images/a.webp", "ftp://example.com/a.webp", "/images/a b.webp", "/images/a\n.webp", tooLong).forEach {
                shouldThrow<IllegalArgumentException> { ImageUrl(it) }
            }
            ImageUrl("/" + "a".repeat(ImageUrl.MAX_LENGTH - 1)).value.length shouldBe ImageUrl.MAX_LENGTH
        }

        test("Money 는 0 이상이고 덧셈이 넘치면 실패한다") {
            Money(0) shouldBe Money.ZERO
            (Money(1_000) + Money(2_500)) shouldBe Money(3_500)
            shouldThrow<IllegalArgumentException> { Money(-1) }
            shouldThrow<ArithmeticException> { Money(Long.MAX_VALUE) + Money(1) }
        }
    })
