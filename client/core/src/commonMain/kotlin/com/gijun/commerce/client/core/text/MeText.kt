package com.gijun.commerce.client.core.text

import com.gijun.commerce.client.contract.UserRole

object MeText {
    const val TITLE = "내 정보"
    const val LEAD = "로그인한 이메일과 내 주문을 봅니다."
    const val INFO = "회원 정보"
    const val INFO_LOADING = "회원 정보를 불러오는 중"
    const val ROLE = "역할"
    const val ORDERS_BY_STATUS = "주문 상태별로 보기"
    const val RECENT_ORDERS = "최근 주문"

    fun role(role: UserRole): String =
        when (role) {
            UserRole.USER -> "회원"
            UserRole.ADMIN -> NavText.ADMIN
        }
}
