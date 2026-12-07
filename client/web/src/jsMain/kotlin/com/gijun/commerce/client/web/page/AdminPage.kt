package com.gijun.commerce.client.web.page

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock

@Composable
fun AdminPage() {
    PageHeader("관리자", "분류 · 상품 · 재고 · 배송을 다룹니다.")
    Card {
        StateBlock("settings", "관리자 화면을 만드는 중입니다", "분류 만들기, 상품 등록 · 공개, 입고, 출고 · 배송 완료가 여기에 옵니다.")
    }
}
