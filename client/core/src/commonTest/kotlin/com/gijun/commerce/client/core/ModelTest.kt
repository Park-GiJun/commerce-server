package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.model.Cart
import com.gijun.commerce.client.core.model.CartLine
import com.gijun.commerce.client.core.model.ExactMath
import com.gijun.commerce.client.core.state.Listed
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.state.listed
import com.gijun.commerce.client.core.text.ErrorText
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

class ModelTest :
    FunSpec({
        test("장바구니 금액은 단가 × 수량의 합이다") {
            val cart = Cart(listOf(CartLine("P0001", "사과", 1_500, 3), CartLine("P0002", "배", 20_000, 2)))
            cart.lines.first().lineAmount shouldBe 4_500
            cart.itemsAmount shouldBe 44_500
            Cart().itemsAmount shouldBe 0
        }

        test("넘침이 나면 계산이 예외를 던진다") {
            ExactMath.multiply(2, 3) shouldBe 6
            ExactMath.multiply(0, Long.MAX_VALUE) shouldBe 0
            ExactMath.add(Long.MAX_VALUE - 1, 1) shouldBe Long.MAX_VALUE
            shouldThrow<ArithmeticException> { ExactMath.multiply(Long.MAX_VALUE, 2) }
            shouldThrow<ArithmeticException> { ExactMath.multiply(Long.MIN_VALUE, -1) }
            shouldThrow<ArithmeticException> { ExactMath.add(Long.MAX_VALUE, 1) }
            shouldThrow<ArithmeticException> { CartLine("P0001", "사과", Long.MAX_VALUE, 2).lineAmount }
        }

        test("원 표기는 세 자리마다 끊는다") {
            Format.won(0) shouldBe "0원"
            Format.won(999) shouldBe "999원"
            Format.won(3_000) shouldBe "3,000원"
            Format.won(100_000_000_000) shouldBe "100,000,000,000원"
            Format.number(-1_234) shouldBe "-1,234"
        }

        test("오류 문구는 서버 메시지, 에러코드, 알 수 없음 순으로 고른다") {
            ErrorText.of(ApiException(ApiErrorCode.CART_EMPTY, "서버가 준 문구")) shouldBe "서버가 준 문구"
            ErrorText.of(ApiException(ApiErrorCode.CART_EMPTY)) shouldBe "장바구니가 비어 있습니다"
            ErrorText.of(ApiException("SOMETHING_NEW", "")) shouldBe ErrorText.UNKNOWN
            ErrorText.of(IllegalStateException("boom")) shouldBe ErrorText.UNKNOWN
        }

        test("Load 는 실패를 문구로 바꾼다") {
            Load.of { 1 } shouldBe Load.Ready(1)
            val failed = Load.of<Int> { throw ApiException(ApiErrorCode.PRODUCT_NOT_FOUND) }
            failed.shouldBeInstanceOf<Load.Failed>()
            failed.message shouldBe "상품을 찾을 수 없습니다"
        }

        test("새 조건을 불러오는 동안에는 앞 조건의 목록을 그 조건과 함께 보인다") {
            val last = Listed("최신순", listOf(1, 2))
            Load.Loading.listed("낮은 가격순", last) shouldBe last
            Load.Loading.listed<String, List<Int>>("최신순", null) shouldBe null
        }

        test("새 조건의 결과가 오면 앞 목록을 버린다") {
            val last = Listed("최신순", listOf(1, 2))
            Load.Ready(listOf(3)).listed("낮은 가격순", last) shouldBe Listed("낮은 가격순", listOf(3))
            Load.Failed("실패", IllegalStateException()).listed("낮은 가격순", last) shouldBe null
        }
    })
