package com.gijun.commerce.contracts.vo

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.long
import io.kotest.property.checkAll

@DisplayName("수량")
class QuantityTest :
    FunSpec({
        test("0 이상이면 만들어지고 값이 그대로다") {
            Quantity(0) shouldBe Quantity.ZERO
            Quantity(0).value shouldBe 0L
            Quantity(1).value shouldBe 1L
            Quantity(Long.MAX_VALUE).value shouldBe Long.MAX_VALUE
            checkAll(Arb.long(0L..Long.MAX_VALUE)) { Quantity(it).value shouldBe it }
        }

        test("음수면 만들어지지 않는다") {
            shouldThrow<IllegalArgumentException> { Quantity(-1) }
            shouldThrow<IllegalArgumentException> { Quantity(Long.MIN_VALUE) }
            checkAll(Arb.long(Long.MIN_VALUE..-1L)) { shouldThrow<IllegalArgumentException> { Quantity(it) } }
        }

        test("더하면 두 값의 합이다") {
            (Quantity(3) + Quantity(4)) shouldBe Quantity(7)
            (Quantity(5) + Quantity.ZERO) shouldBe Quantity(5)
            checkAll(Arb.long(0L..1_000_000_000L), Arb.long(0L..1_000_000_000L)) { a, b ->
                (Quantity(a) + Quantity(b)).value shouldBe a + b
            }
        }

        test("더한 값이 Long 을 넘치면 실패한다") {
            shouldThrow<ArithmeticException> { Quantity(Long.MAX_VALUE) + Quantity(1) }
        }

        test("값의 크기로 비교한다") {
            Quantity(1) shouldBeLessThan Quantity(2)
            Quantity(2) shouldBeGreaterThan Quantity.ZERO
            Quantity(2).compareTo(Quantity(2)) shouldBe 0
        }

        test("문자열은 감싼 숫자다") {
            Quantity(12).toString() shouldBe "12"
        }
    })
