package com.gijun.commerce.client.web.page

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock

@Composable
fun CartPage() {
    PageHeader("장바구니", "상품당 한 줄, 수량 1~99, 20줄까지 담습니다.")
    Card {
        StateBlock("shopping-cart", "장바구니 화면을 만드는 중입니다", "담기 · 수량 바꾸기 · 빼기와 주문 접수가 여기에 옵니다.")
    }
}
