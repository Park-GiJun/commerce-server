package com.gijun.commerce.client.core

import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.model.ProductPage
import com.gijun.commerce.client.core.model.ProductQuery
import com.gijun.commerce.client.core.rule.ProductList
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.ShopText
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class ProductListTest :
    FunSpec({
        fun product(
            number: Int,
            price: Long = 10_000,
        ) = Product("P-$number", "C-1", "상품 $number", "", price)

        fun products(range: IntRange) = range.map { product(it) }

        test("더 보기로 받은 상품은 뒤에 붙고 커서는 새 것이 된다") {
            val shown = ProductPage(products(1..2), "c-2")
            ProductList.appended(shown, ProductPage(products(3..4), "c-4")) shouldBe ProductPage(products(1..4), "c-4")
            ProductList.appended(shown, ProductPage(products(3..3), null)) shouldBe ProductPage(products(1..3), null)
        }

        test("남겨 둔 목록의 앞이 새 첫 쪽과 같으면 남겨 둔 목록을 쓴다") {
            val kept = ProductPage(products(1..4), "c-4")
            ProductList.refreshed(kept, ProductPage(products(1..2), "c-2")) shouldBe kept
        }

        test("남겨 둔 목록이 없거나 앞이 달라졌으면 새 첫 쪽을 쓴다") {
            val first = ProductPage(products(1..2), "c-2")
            val kept = ProductPage(products(1..4), "c-4")
            ProductList.refreshed(null, first) shouldBe first
            ProductList.refreshed(kept, ProductPage(listOf(product(9), product(1)), "c-1")) shouldBe ProductPage(listOf(product(9), product(1)), "c-1")
            ProductList.refreshed(kept, ProductPage(listOf(product(1, price = 20_000), product(2)), "c-2")) shouldBe
                ProductPage(listOf(product(1, price = 20_000), product(2)), "c-2")
        }

        test("새 첫 쪽이 목록의 전부면 남겨 둔 목록을 버린다") {
            val kept = ProductPage(products(1..4), "c-4")
            ProductList.refreshed(kept, ProductPage(products(1..2), null)) shouldBe ProductPage(products(1..2), null)
            ProductList.refreshed(ProductPage(products(1..2), "c-2"), ProductPage(products(1..2), "c-9")) shouldBe ProductPage(products(1..2), "c-9")
        }

        test("한 쪽보다 많이 보고 있으면 더 보기를 누른 목록이다") {
            val query = ProductQuery(size = 2)
            ProductList.sawMore(query, ProductPage(products(1..2), null)) shouldBe false
            ProductList.sawMore(query, ProductPage(products(1..3), null)) shouldBe true
        }

        test("목록과 메인의 안내 문구는 받은 값을 넣어 만든다") {
            ShopText.searchChip("키보드") shouldBe "검색어: 키보드"
            ShopText.allSeen(23) shouldBe "상품 23개를 모두 봤습니다"
            ShopText.productNumber("P-1") shouldBe "상품 번호 P-1"
            DisplayText.failed("기획전", "잠시 뒤 다시 시도해 주세요") shouldBe "기획전을(를) 불러오지 못했습니다. 잠시 뒤 다시 시도해 주세요"
        }
    })
