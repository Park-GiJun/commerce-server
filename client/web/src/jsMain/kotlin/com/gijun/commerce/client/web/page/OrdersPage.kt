package com.gijun.commerce.client.web.page

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock

@Composable
fun OrdersPage() {
    PageHeader("주문 내역", "주문 상태 · 결제 · 배송을 봅니다.")
    Card {
        StateBlock("receipt", "주문 내역 화면을 만드는 중입니다", "주문 목록, 결제, 결제 전 취소, 배송 조회가 여기에 옵니다.")
    }
}
