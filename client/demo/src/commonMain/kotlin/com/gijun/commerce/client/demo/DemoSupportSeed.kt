package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.model.Faq
import com.gijun.commerce.client.core.model.FaqCategory
import com.gijun.commerce.client.core.model.Notice
import com.gijun.commerce.client.core.model.NoticeCategory

object DemoSupportSeed {
    private const val MILLIS_PER_DAY = 86_400_000L
    private const val DAYS_PER_ERA = 146_097L
    private const val DAYS_TO_EPOCH = 719_468L
    private const val YEARS_PER_ERA = 400L
    private const val MONTHS_PER_YEAR = 12
    private const val MARCH = 3

    private val FREE_FROM = Format.won(CommerceRules.FREE_SHIPPING_THRESHOLD)
    private val FEE = Format.won(CommerceRules.SHIPPING_FEE)
    private const val WINDOW = CommerceRules.PAYMENT_WINDOW_MINUTES
    private const val GRACE = CommerceRules.EXPIRY_GRACE_MINUTES
    private const val CARD_LENGTH = CommerceRules.CARD_NUMBER_LENGTH
    private const val CARD_KEPT = CommerceRules.CARD_LAST_DIGITS
    private const val NO_FUNDS = CommerceRules.CARD_SUFFIX_INSUFFICIENT_FUNDS
    private const val EXPIRED = CommerceRules.CARD_SUFFIX_CARD_EXPIRED
    private const val QUANTITY_MAX = CommerceRules.CART_QUANTITY_MAX
    private const val LINE_LIMIT = CommerceRules.CART_LINE_LIMIT

    fun utcMillis(
        year: Int,
        month: Int,
        day: Int,
    ): Long {
        val shiftedYear = if (month < MARCH) year - 1L else year.toLong()
        val era = shiftedYear.floorDiv(YEARS_PER_ERA)
        val yearOfEra = shiftedYear - era * YEARS_PER_ERA
        val shiftedMonth = (month + MONTHS_PER_YEAR - MARCH) % MONTHS_PER_YEAR
        val dayOfYear = (153L * shiftedMonth + 2) / 5 + day - 1
        val dayOfEra = yearOfEra * 365 + yearOfEra / 4 - yearOfEra / 100 + dayOfYear
        return (era * DAYS_PER_ERA + dayOfEra - DAYS_TO_EPOCH) * MILLIS_PER_DAY
    }

    val NOTICES: List<Notice> =
        listOf(
            Notice(
                noticeId = "N0001",
                category = NoticeCategory.SERVICE,
                title = "Takt는 포트폴리오로 만든 가게입니다. 실제 결제와 배송은 없습니다",
                paragraphs =
                    listOf(
                        "Takt는 게이밍 주변기기를 파는 가상의 브랜드이고, 이 가게는 커머스 시스템을 공부하며 만든 포트폴리오입니다.",
                        "주문 · 결제 · 배송은 화면에서 끝까지 해 볼 수 있지만 모두 모의입니다. 결제는 카드사에 요청을 보내지 않아 돈이 나가지 않고, 배송은 택배사에 맡기지 않아 물건이 가지 않습니다.",
                        "카드 번호 칸에는 실제 카드 번호를 넣지 마세요. 숫자 ${CARD_LENGTH}자리면 무엇이든 됩니다.",
                    ),
                postedAtMillis = utcMillis(2026, 12, 1),
                pinned = true,
            ),
            Notice(
                noticeId = "N0002",
                category = NoticeCategory.SERVICE,
                title = "장바구니와 주문 내역은 지금 쓰는 브라우저에 저장됩니다",
                paragraphs =
                    listOf(
                        "지금 이 가게의 장바구니 · 주문 · 결제 · 배송 기록은 서버가 아니라 지금 쓰는 브라우저에 저장됩니다.",
                        "그래서 다른 기기나 다른 브라우저에서는 같은 이메일로 로그인해도 주문 내역이 보이지 않습니다. 브라우저의 사이트 데이터를 지우면 기록도 처음 상태로 돌아갑니다.",
                    ),
                postedAtMillis = utcMillis(2026, 12, 3),
            ),
            Notice(
                noticeId = "N0003",
                category = NoticeCategory.SHIPPING,
                title = "배송비 안내: 상품 금액 $FREE_FROM 이상은 무료 배송",
                paragraphs =
                    listOf(
                        "한 주문의 상품 금액 합이 $FREE_FROM 이상이면 배송비가 없습니다. 그보다 적으면 배송비는 ${FEE}입니다.",
                        "배송비는 장바구니와 주문서에서 미리 볼 수 있고, 결제 금액은 상품 금액에 배송비를 더한 값입니다. 쿠폰 · 적립금 · 수수료는 없습니다.",
                    ),
                postedAtMillis = utcMillis(2026, 12, 5),
                pinned = true,
            ),
            Notice(
                noticeId = "N0004",
                category = NoticeCategory.ORDER,
                title = "결제는 재고가 잡힌 때부터 ${WINDOW}분 안에 해 주세요",
                paragraphs =
                    listOf(
                        "주문을 내면 먼저 상품마다 재고를 잡습니다. 재고가 잡히면 주문이 결제 대기로 바뀌고, 그때부터 ${WINDOW}분이 결제 시한입니다.",
                        "시한 안에 결제하지 않으면 주문은 만료되어 취소되고 잡아 둔 재고는 다른 주문이 쓸 수 있게 풀립니다. 남은 시간은 주문 상세에서 볼 수 있습니다.",
                        "결제가 거절되어도 시한이 남아 있으면 같은 주문에서 다시 결제할 수 있습니다.",
                    ),
                postedAtMillis = utcMillis(2026, 12, 8),
            ),
            Notice(
                noticeId = "N0005",
                category = NoticeCategory.ORDER,
                title = "결제한 뒤의 취소 · 환불은 준비 중입니다",
                paragraphs =
                    listOf(
                        "지금은 결제하기 전, 곧 결제 대기 상태의 주문만 주문 상세에서 취소할 수 있습니다.",
                        "결제를 마친 주문을 취소하거나 환불받는 기능은 아직 없습니다. 준비되면 공지로 알리겠습니다. 결제는 모의라 그동안에도 실제로 나간 돈은 없습니다.",
                    ),
                postedAtMillis = utcMillis(2026, 12, 10),
            ),
            Notice(
                noticeId = "N0006",
                category = NoticeCategory.PRODUCT,
                title = "Takt 라인업을 공개했습니다",
                paragraphs =
                    listOf(
                        "키보드 Kadenz · Tenuto, 마우스 Akzent · Synkope, 마우스패드 Fermate, 컨트롤러 Rondo, 헤드셋 Resonanz · Oktave, 이어폰 Motiv, 스피커 Akkord, 마이크 Arie, 웹캠 · 조명 Blende, 액세서리 Coda를 공개했습니다.",
                        "라인 이름은 박자와 음악의 말에서 지었습니다. 제품 · 사양 · 가격은 모두 이 가게를 위해 지어낸 것이고 실제로 파는 물건이 아닙니다.",
                    ),
                postedAtMillis = utcMillis(2026, 12, 13),
            ),
            Notice(
                noticeId = "N0007",
                category = NoticeCategory.SERVICE,
                title = "공지사항 · 자주 묻는 질문 · 고객센터를 열었습니다",
                paragraphs =
                    listOf(
                        "가게 소식은 공지사항에, 주문 · 결제 · 배송 · 취소에 대해 자주 묻는 것은 자주 묻는 질문에 모았습니다. 화면 맨 아래의 링크로 들어옵니다.",
                        "고객센터에서는 가장 많이 묻는 질문과 최근 공지를 한 번에 봅니다. 1:1 문의는 아직 받지 않습니다.",
                    ),
                postedAtMillis = utcMillis(2026, 12, 13),
            ),
        )

    val FAQS: List<Faq> =
        listOf(
            Faq(
                faqId = "F0001",
                category = FaqCategory.ORDER_PAYMENT,
                question = "결제하면 실제로 돈이 나가나요?",
                paragraphs =
                    listOf(
                        "아니요. Takt는 포트폴리오로 만든 가게이고 결제는 모의입니다. 카드사에 요청을 보내지 않아 돈이 나가지 않습니다.",
                        "카드 번호는 숫자 ${CARD_LENGTH}자리면 무엇이든 되니 실제 카드 번호는 넣지 마세요. 가게는 번호의 끝 ${CARD_KEPT}자리만 남깁니다.",
                    ),
            ),
            Faq(
                faqId = "F0002",
                category = FaqCategory.SHIPPING,
                question = "배송비는 얼마인가요?",
                paragraphs =
                    listOf(
                        "한 주문의 상품 금액 합이 $FREE_FROM 이상이면 무료이고, 그보다 적으면 ${FEE}입니다.",
                        "장바구니와 주문서의 금액 요약에서 배송비를 미리 볼 수 있습니다.",
                    ),
            ),
            Faq(
                faqId = "F0003",
                category = FaqCategory.ORDER_PAYMENT,
                question = "결제는 언제까지 해야 하나요?",
                paragraphs =
                    listOf(
                        "재고가 잡혀 주문이 결제 대기로 바뀐 때부터 ${WINDOW}분 안입니다. 남은 시간은 주문 상세에 나옵니다.",
                        "시한이 지나면 주문은 만료되어 취소되고 잡아 둔 재고가 풀립니다. 다시 사려면 장바구니에 담아 새로 주문해 주세요.",
                    ),
            ),
            Faq(
                faqId = "F0004",
                category = FaqCategory.CANCEL_RETURN,
                question = "주문을 취소하고 싶어요",
                paragraphs =
                    listOf(
                        "결제하기 전, 곧 결제 대기 상태일 때만 취소할 수 있습니다. 주문 내역에서 주문을 골라 주문 상세의 취소 버튼을 누릅니다.",
                        "취소하면 잡아 둔 재고가 풀립니다. 결제를 마친 주문은 지금 취소할 수 없습니다.",
                    ),
            ),
            Faq(
                faqId = "F0005",
                category = FaqCategory.SHIPPING,
                question = "배송이 어디까지 왔는지 어디서 보나요?",
                paragraphs =
                    listOf(
                        "주문 내역에서 주문을 고르면 주문 상세에 배송 조회가 있습니다. 결제되면 배송 준비, 가게가 보내면 출고(송장 번호가 붙습니다), 도착하면 배송 완료로 바뀝니다.",
                        "배송 상태는 가게 관리자가 바꾸는 값입니다. 실제 택배사에 맡기지 않아 택배사 사이트에서는 송장 번호가 조회되지 않습니다.",
                    ),
            ),
            Faq(
                faqId = "F0006",
                category = FaqCategory.ORDER_PAYMENT,
                question = "어떤 결제 수단을 쓸 수 있나요?",
                paragraphs =
                    listOf(
                        "카드 한 가지입니다. 카드 번호 ${CARD_LENGTH}자리만 받고, 유효기간이나 비밀번호는 받지 않습니다.",
                        "한 주문에 승인되는 결제는 한 번뿐입니다.",
                    ),
            ),
            Faq(
                faqId = "F0007",
                category = FaqCategory.ORDER_PAYMENT,
                question = "결제가 거절됐어요",
                paragraphs =
                    listOf(
                        "결제 시한이 남아 있으면 같은 주문의 주문 상세에서 다시 결제할 수 있습니다. 거절된 결제는 결제 내역에 사유와 함께 남습니다.",
                        "모의 결제는 카드 번호의 끝 ${CARD_KEPT}자리로 결과를 정합니다. ${NO_FUNDS}으로 끝나면 잔액 부족, ${EXPIRED}로 끝나면 유효기간 만료로 거절하고 나머지는 승인합니다.",
                    ),
            ),
            Faq(
                faqId = "F0008",
                category = FaqCategory.ORDER_PAYMENT,
                question = "주문이 거절됐어요",
                paragraphs =
                    listOf(
                        "주문한 상품 가운데 하나라도 재고가 모자라면 주문 전체가 거절됩니다. 일부만 받는 주문은 없습니다.",
                        "거절된 주문의 주문 상세에 어느 상품이 얼마나 모자랐는지 나옵니다. 장바구니는 그대로 남아 있으니 수량을 줄이거나 그 상품을 빼고 다시 주문해 주세요.",
                    ),
            ),
            Faq(
                faqId = "F0009",
                category = FaqCategory.ORDER_PAYMENT,
                question = "장바구니에는 얼마나 담을 수 있나요?",
                paragraphs =
                    listOf(
                        "상품 한 가지에 1개부터 ${QUANTITY_MAX}개까지, 모두 ${LINE_LIMIT}가지까지 담을 수 있습니다.",
                        "주문은 장바구니에 담긴 것 전체를 한 번에 냅니다. 일부만 골라 주문할 수 없으니 이번에 사지 않을 상품은 장바구니에서 빼 주세요.",
                    ),
            ),
            Faq(
                faqId = "F0010",
                category = FaqCategory.ORDER_PAYMENT,
                question = "쿠폰이나 적립금이 있나요?",
                paragraphs =
                    listOf(
                        "없습니다. 쿠폰 · 적립금 · 수수료가 없고, 결제 금액은 상품 금액에 배송비를 더한 값입니다.",
                    ),
            ),
            Faq(
                faqId = "F0011",
                category = FaqCategory.ORDER_PAYMENT,
                question = "주문한 뒤에 상품 가격이 바뀌면 어떻게 되나요?",
                paragraphs =
                    listOf(
                        "주문 금액은 주문을 낸 순간의 가격으로 정해지고 그 뒤에는 바뀌지 않습니다.",
                    ),
            ),
            Faq(
                faqId = "F0012",
                category = FaqCategory.SHIPPING,
                question = "주문한 물건이 실제로 배송되나요?",
                paragraphs =
                    listOf(
                        "아니요. 실제 택배사에 맡기지 않아 물건이 가지 않습니다. 배송 준비 · 출고 · 배송 완료는 가게 안에서만 바뀌는 상태입니다.",
                        "주문서의 배송지에는 실제 주소와 연락처를 넣지 않아도 됩니다. 형식만 봅니다.",
                    ),
            ),
            Faq(
                faqId = "F0013",
                category = FaqCategory.SHIPPING,
                question = "주문한 뒤에 배송지를 바꿀 수 있나요?",
                paragraphs =
                    listOf(
                        "주문을 낸 뒤에 배송지를 바꾸는 기능은 없습니다.",
                        "아직 결제하지 않았다면 주문을 취소하고 새 배송지로 다시 주문해 주세요.",
                    ),
            ),
            Faq(
                faqId = "F0014",
                category = FaqCategory.CANCEL_RETURN,
                question = "결제한 뒤에 취소하거나 환불받을 수 있나요?",
                paragraphs =
                    listOf(
                        "아직 안 됩니다. 결제를 마친 주문의 취소 · 환불은 준비 중입니다.",
                        "결제는 모의라 실제로 나간 돈은 없습니다.",
                    ),
            ),
            Faq(
                faqId = "F0015",
                category = FaqCategory.CANCEL_RETURN,
                question = "반품이나 교환은 어떻게 하나요?",
                paragraphs =
                    listOf(
                        "반품 · 교환 기능은 없습니다. 실제로 보내는 물건이 없어 돌려보낼 것도 없습니다.",
                    ),
            ),
            Faq(
                faqId = "F0016",
                category = FaqCategory.CANCEL_RETURN,
                question = "결제하지 않고 그대로 두면 어떻게 되나요?",
                paragraphs =
                    listOf(
                        "결제 시한 ${WINDOW}분이 지나면 그 주문에는 더 결제할 수 없고, 시한에서 ${GRACE}분쯤 더 지난 뒤 주문이 만료되어 취소로 바뀝니다. 잡아 둔 재고는 그때 풀립니다.",
                        "만료된 주문은 주문 내역에 취소로 남습니다.",
                    ),
            ),
            Faq(
                faqId = "F0017",
                category = FaqCategory.CANCEL_RETURN,
                question = "취소된 주문인데 결제가 승인됐다고 나와요",
                paragraphs =
                    listOf(
                        "취소 · 만료와 결제가 거의 같은 때에 겹치면 드물게 주문은 취소됐는데 결제는 승인으로 남을 수 있습니다. 주문 상세에 안내가 함께 나옵니다.",
                        "이 결제의 환불은 준비 중입니다. 결제는 모의라 실제로 나간 돈은 없습니다.",
                    ),
            ),
            Faq(
                faqId = "F0018",
                category = FaqCategory.MEMBER,
                question = "회원 가입은 어떻게 하나요?",
                paragraphs =
                    listOf(
                        "로그인 화면의 회원 가입에서 이메일과 비밀번호를 넣으면 됩니다. 이메일 인증은 없고, 실제로 쓰는 주소가 아니어도 됩니다.",
                        "지금은 형식만 봅니다. 비밀번호는 저장하지 않고 맞는지도 확인하지 않아서, 가입하지 않은 이메일로도 로그인됩니다. 다른 곳에서 쓰는 비밀번호를 넣지 마세요.",
                    ),
            ),
            Faq(
                faqId = "F0019",
                category = FaqCategory.MEMBER,
                question = "로그인하지 않고도 볼 수 있나요?",
                paragraphs =
                    listOf(
                        "상품 · 순위 · 이벤트 · 기획전 · 공지사항 · 자주 묻는 질문은 로그인 없이 봅니다.",
                        "장바구니 · 주문서 · 주문 내역 · 내 정보 · 맞춤상품은 로그인한 뒤에 볼 수 있고, 자기 것만 보입니다.",
                    ),
            ),
            Faq(
                faqId = "F0020",
                category = FaqCategory.MEMBER,
                question = "다른 기기에서 로그인하면 주문 내역이 보이지 않아요",
                paragraphs =
                    listOf(
                        "지금 이 가게의 장바구니와 주문 기록은 지금 쓰는 브라우저에 저장됩니다. 다른 기기나 다른 브라우저에는 그 기록이 없습니다.",
                        "브라우저의 사이트 데이터를 지우면 기록도 처음 상태로 돌아갑니다.",
                    ),
            ),
            Faq(
                faqId = "F0021",
                category = FaqCategory.PRODUCT_WARRANTY,
                question = "Takt는 실제로 있는 브랜드인가요?",
                paragraphs =
                    listOf(
                        "아니요. Takt는 이 가게를 위해 지어낸 가상의 게이밍 주변기기 브랜드입니다. 제품 이름 · 사양 · 가격 · 그림이 모두 지어낸 것입니다.",
                    ),
            ),
            Faq(
                faqId = "F0022",
                category = FaqCategory.PRODUCT_WARRANTY,
                question = "제품 보증이나 수리를 받을 수 있나요?",
                paragraphs =
                    listOf(
                        "실제로 파는 물건이 없어 보증 · 수리도 없습니다.",
                    ),
            ),
            Faq(
                faqId = "F0023",
                category = FaqCategory.PRODUCT_WARRANTY,
                question = "재고가 얼마나 남았는지 볼 수 있나요?",
                paragraphs =
                    listOf(
                        "상품 화면에는 남은 수량이 나오지 않습니다. 재고는 주문을 낼 때 확인하고, 모자라면 주문이 거절되며 모자란 상품과 수량을 알려 드립니다.",
                        "재고는 가게 관리자가 입고하면 늘어납니다. 재입고 알림은 없습니다.",
                    ),
            ),
            Faq(
                faqId = "F0024",
                category = FaqCategory.PRODUCT_WARRANTY,
                question = "원하는 상품을 어떻게 찾나요?",
                paragraphs =
                    listOf(
                        "화면 위의 분류 줄에서 분류를 고르거나 검색창에 상품명의 일부를 넣어 찾습니다. 검색은 상품명에서만 찾습니다.",
                        "목록은 최신순 · 낮은 가격순 · 높은 가격순으로 볼 수 있습니다.",
                    ),
            ),
        )
}
