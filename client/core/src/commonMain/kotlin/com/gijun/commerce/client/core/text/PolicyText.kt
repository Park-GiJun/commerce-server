package com.gijun.commerce.client.core.text

import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.store.StorageKeys

data class PolicySection(
    val title: String,
    val paragraphs: List<String>,
    val stored: List<StoredItem> = emptyList(),
)

data class StoredItem(
    val key: String,
    val body: String,
)

object PolicyText {
    const val TERMS = "이용약관"
    const val TERMS_LEAD = "실제 가게가 아닌 포트폴리오를 둘러볼 때 알아 둘 것입니다."
    const val PRIVACY = "개인정보 안내"
    const val PRIVACY_LEAD = "넣은 값이 어디에 남고 어디로 가는지 적었습니다."
    const val SIGNUP_BEFORE = "가입하기 전에 볼 것:"

    val STORED: List<StoredItem> =
        listOf(
            StoredItem(StorageKeys.DEMO_USER, "로그인한 이메일. 로그아웃하면 지웁니다."),
            StoredItem(StorageKeys.DEMO_ROLE, "회원인지 관리자인지. 로그아웃하면 지웁니다."),
            StoredItem(
                StorageKeys.DEMO_STATE,
                "가입한 이메일, 장바구니, 주문과 배송지(받는 사람 · 연락처 · 주소), 결제 기록, 구매 이력, " +
                    "관리자 화면에서 바꾼 분류 · 상품 · 재고 · 배송 · 이벤트 · 기획전.",
            ),
            StoredItem(StorageKeys.DEMO_UPLOADS, "관리자 화면에서 올린 상품 그림의 목록."),
            StoredItem(StorageKeys.DEMO_UPLOAD_PREFIX, "관리자 화면에서 올린 상품 그림. 이 이름 뒤에 그림 주소가 붙습니다."),
            StoredItem(StorageKeys.BACKEND, "주소의 ?backend= 로 고른 연결 방식."),
            StoredItem(StorageKeys.THEME, "밝은 화면과 어두운 화면 가운데 고른 것."),
        )

    val TERMS_SECTIONS: List<PolicySection> =
        listOf(
            PolicySection(
                "실제 가게가 아닙니다",
                listOf(
                    "${ShopText.NAME}는 커머스 시스템을 공부하며 만든 포트폴리오입니다. 브랜드 · 제품 · 사양 · 가격 · 그림은 지어낸 것이고, 물건을 파는 회사가 없습니다.",
                    "이 글은 법적 효력이 있는 약관이 아닙니다. 이 화면들을 어떻게 쓰면 되는지 적은 안내입니다.",
                ),
            ),
            PolicySection(
                "주문 · 결제 · 배송은 모의입니다",
                listOf(
                    "주문하고 결제해도 돈이 나가지 않고 물건이 가지 않습니다. 결제의 승인과 거절은 카드 번호 끝자리로 정하는 모의 결과입니다.",
                    "결제하기 전의 주문은 주문 상세에서 취소할 수 있습니다. 결제한 뒤의 취소와 환불은 아직 없습니다.",
                ),
            ),
            PolicySection(
                "가입과 로그인",
                listOf(
                    "이메일과 비밀번호의 형식만 봅니다. 이메일 인증이 없고, 비밀번호가 맞는지 확인하지 않습니다.",
                    "그래서 이 브라우저에서 같은 이메일을 넣으면 누구나 같은 주문 내역을 봅니다. 실제로 쓰는 이메일 · 비밀번호 · 배송지 · 카드 번호를 넣지 마세요.",
                ),
            ),
            PolicySection(
                "관리자 화면",
                listOf(
                    "관리자 화면도 누구나 써 볼 수 있습니다. 거기서 바꾼 것은 지금 쓰는 브라우저에만 남고 다른 방문자에게 보이지 않습니다.",
                ),
            ),
            PolicySection(
                "바뀌거나 멈출 수 있습니다",
                listOf(
                    "공부하며 고치는 가게라 화면과 기능이 바뀌거나 잠시 열리지 않을 수 있습니다. 저장된 내용이 처음 상태로 돌아갈 수도 있습니다.",
                ),
            ),
        )

    val PRIVACY_SECTIONS: List<PolicySection> =
        listOf(
            PolicySection(
                "실제 정보를 넣지 마세요",
                listOf(
                    "연습용 가게라 이메일 · 비밀번호 · 배송지 · 카드 번호의 형식만 봅니다. 지어낸 값으로도 모든 화면을 볼 수 있습니다.",
                ),
            ),
            PolicySection(
                "이 브라우저에 남는 것",
                listOf(
                    "아래 항목은 지금 쓰는 브라우저의 저장소(localStorage)에 남습니다. 같은 브라우저를 쓰는 다른 사람도 볼 수 있습니다.",
                    "보던 스크롤 위치도 방문 기록에 남습니다. 뒤로 갔을 때 같은 자리를 보여 주는 데만 씁니다.",
                ),
                STORED,
            ),
            PolicySection(
                "남기지 않는 것",
                listOf(
                    "비밀번호는 글자 수만 본 뒤 버립니다. 저장하지 않고 서버로 보내지도 않습니다.",
                    "카드 번호는 끝 ${CommerceRules.CARD_LAST_DIGITS}자리만 결제 기록에 남깁니다. 카드사나 결제 대행사에 보내지 않습니다.",
                    "쿠키를 쓰지 않고, 방문 통계나 광고 도구를 넣지 않았습니다.",
                ),
            ),
            PolicySection(
                "서버로 가는 것",
                listOf(
                    "화면 파일과 그림은 서버에서 받아 옵니다. 분류 · 상품 · 이벤트 · 기획전을 서버에서 읽을 때는 고른 분류와 검색어가 함께 갑니다.",
                    "로그인한 이메일, 배송지, 주문과 결제 내용은 보내지 않습니다.",
                    "요청을 받은 서버에는 접속한 IP 주소와 시각 같은 기록이 남을 수 있습니다.",
                ),
            ),
            PolicySection(
                "지우는 방법",
                listOf(
                    "로그아웃하면 로그인한 이메일과 역할이 지워집니다. 나머지까지 지우려면 브라우저 설정에서 이 사이트의 데이터를 지워 주세요.",
                    "가게를 고치면서 저장하는 모양이 바뀌면 저장된 내용이 예고 없이 처음 상태로 돌아갑니다.",
                ),
            ),
        )
}
