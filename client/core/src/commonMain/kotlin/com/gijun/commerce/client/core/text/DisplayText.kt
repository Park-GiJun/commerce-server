package com.gijun.commerce.client.core.text

import com.gijun.commerce.client.contract.DisplayRules
import com.gijun.commerce.client.contract.DisplayStatus
import com.gijun.commerce.client.contract.PromotionPlacement
import com.gijun.commerce.client.contract.RecommendationBasis
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.nav.RankingKind
import com.gijun.commerce.client.core.rule.DisplayField

object DisplayText {
    const val MAIN = "홈"
    const val PROMOTION = "이벤트"
    const val STRIP_LABEL = "이벤트 알림"
    const val BANNERS = "이벤트 배너"
    const val BANNER_PREVIOUS = "앞 배너"
    const val BANNER_NEXT = "다음 배너"
    const val BANNER_GO = "자세히 보기"
    const val SHORTCUTS = "분류 바로가기"
    const val EXHIBITIONS = "기획전"
    const val EXHIBITION = "기획전"
    const val EXHIBITION_MORE = "기획전 전체 보기"
    const val PROMOTIONS_AND_EXHIBITIONS = "이벤트 · 기획전"
    const val PROMOTIONS_AND_EXHIBITIONS_SUB = "지금 진행 중인 이벤트와 기획전입니다"
    const val DISPLAY_EMPTY_TITLE = "지금 진행 중인 이벤트와 기획전이 없습니다"
    const val DISPLAY_EMPTY_BODY = "새로 시작하면 여기에 모입니다. 그동안 전체 상품을 둘러보세요."
    const val REALTIME = "실시간랭킹"
    const val REALTIME_SUB = "최근 1시간 동안 결제된 수량 순입니다"
    const val POPULAR = "인기상품"
    const val POPULAR_SUB = "최근 7일 동안 결제된 수량 순입니다"
    const val POPULAR_OPEN = "인기상품 순위 보기"
    const val RANKINGS = "상품 순위"
    const val RANKING_KIND = "순위 고르기"
    const val RANKING_LOADING = "순위를 불러오는 중"
    const val RECOMMENDATIONS = "맞춤상품"
    const val RECOMMENDATIONS_EMPTY_TITLE = "골라 드릴 상품이 아직 없습니다"
    const val RECOMMENDATIONS_EMPTY_BODY = "최근 7일 동안 결제된 상품이 생기면 여기에 모입니다."
    const val RECOMMENDATIONS_SIGN_IN = "로그인하면 내가 산 분류의 인기상품을 골라 보여 드립니다"
    const val LOADING_PROMOTIONS = "이벤트를 불러오는 중"
    const val LOADING_EXHIBITIONS = "기획전을 불러오는 중"
    const val LOADING_REALTIME = "실시간랭킹을 불러오는 중"
    const val LOADING_RECOMMENDATIONS = "맞춤상품을 불러오는 중"
    const val FAILED_SUFFIX = "을(를) 불러오지 못했습니다"
    const val MAIN_EMPTY_TITLE = "지금 진행 중인 이벤트와 집계된 판매가 없습니다"
    const val MAIN_EMPTY_BODY = "전체 상품에서 Takt 라인업을 둘러보세요."
    const val EXHIBITION_GONE_TITLE = "지금은 볼 수 없는 기획전입니다"
    const val EXHIBITION_GONE_BODY = "기간이 끝났거나 종료된 기획전입니다."
    const val EXHIBITION_LOADING = "기획전을 불러오는 중"
    const val UNCONNECTED_TITLE = "전시는 아직 gateway에 연결되지 않았습니다"
    const val UNCONNECTED_MAIN_BODY = "이벤트 · 기획전 · 순위 · 맞춤상품은 전시 서비스가 연결되면 이 자리에 나옵니다. 지금은 분류와 상품을 둘러볼 수 있습니다"
    const val UNCONNECTED_EXHIBITION_BODY = "기획전은 전시 서비스가 연결되면 볼 수 있습니다. 지금은 분류와 상품을 둘러볼 수 있습니다"
    const val UNCONNECTED_PAGE_BODY = "이 화면은 전시 서비스가 연결되면 볼 수 있습니다. 지금은 분류와 상품을 둘러볼 수 있습니다"
    const val UNCONNECTED_ADMIN_TITLE = "이벤트 · 기획전 관리는 아직 gateway에 연결되지 않았습니다"
    const val UNCONNECTED_ADMIN_BODY = "이벤트와 기획전을 만들고 공개하는 일은 관리자 로그인이 gateway에 연결되면 여기서 할 수 있습니다. 더미 모드에서는 지금도 됩니다"

    const val ADMIN_PROMOTIONS_SUB = "알림 띠와 배너를 만들고 공개 · 종료합니다. 만든 뒤에는 내용을 고치지 않습니다."
    const val ADMIN_EXHIBITIONS_SUB = "상품을 묶은 기획전을 만들고 공개 · 종료합니다. 만든 뒤에는 내용을 고치지 않습니다."
    const val PUBLISH_WARNING = "공개하면 기간 안에서 메인 화면에 나옵니다. 내용은 고칠 수 없고, 틀렸으면 종료하고 새로 만듭니다."
    const val END_WARNING = "종료하면 기간이 남아 있어도 메인 화면에서 사라지고 되돌릴 수 없습니다."
    const val DISCARD_WARNING = "공개하지 않은 초안을 버립니다. 되돌릴 수 없습니다."
    const val NO_EDIT_HINT = "만든 것은 표에서 \"공개\"를 눌러야 메인 화면에 나옵니다. 시작 시각이 앞으로면 그때부터 보입니다."
    const val IMAGE_HINT_BANNER = "배너는 이미지 주소가 있어야 합니다. 파일을 올리지는 않습니다."
    const val IMAGE_HINT_STRIP = "알림 띠는 이미지가 없어도 됩니다."
    const val LINK_HINT = "누르면 가는 주소입니다. 기획전 상세는 /exhibitions/{기획전 ID} 입니다."
    const val ORDER_HINT = "작은 수가 앞에 나옵니다. 비워 두면 0입니다."
    const val PICK_PRODUCT = "넣을 상품을 골라 주세요"
    const val NO_PRODUCTS_PICKED = "아직 넣은 상품이 없습니다."
    const val VISIBLE = "노출 중"
    const val HIDDEN = "-"

    val exhibitionProductsRule: String =
        "상품을 ${DisplayRules.EXHIBITION_PRODUCTS_MIN}~${DisplayRules.EXHIBITION_PRODUCTS_MAX}개 넣어 주세요. 넣은 순서대로 보입니다"

    fun rank(rank: Int): String = "${rank}위"

    fun ranking(kind: RankingKind): String =
        when (kind) {
            RankingKind.POPULAR -> POPULAR
            RankingKind.REALTIME -> REALTIME
        }

    fun rankingSub(kind: RankingKind): String =
        when (kind) {
            RankingKind.POPULAR -> POPULAR_SUB
            RankingKind.REALTIME -> REALTIME_SUB
        }

    fun rankingEmptyTitle(kind: RankingKind): String =
        when (kind) {
            RankingKind.POPULAR -> "최근 7일 동안 결제된 상품이 없습니다"
            RankingKind.REALTIME -> "최근 1시간 동안 결제된 상품이 없습니다"
        }

    fun rankingEmptyBody(kind: RankingKind): String =
        when (kind) {
            RankingKind.POPULAR -> "주문이 결제되면 여기에 순위가 생깁니다."
            RankingKind.REALTIME -> "인기상품에서 최근 7일의 순위를 볼 수 있습니다."
        }

    fun rankingEnd(count: Int): String =
        if (count >= DisplayRules.RANKING_SIZE_MAX) {
            "순위는 ${DisplayRules.RANKING_SIZE_MAX}위까지 보여 드립니다"
        } else {
            "순위에 든 상품 ${count}개를 모두 봤습니다"
        }

    fun failed(
        area: String,
        reason: String,
    ): String = "$area$FAILED_SUFFIX. $reason"

    fun bannerPosition(
        index: Int,
        count: Int,
    ): String = "${index + 1} / $count"

    fun basis(basis: RecommendationBasis): String =
        when (basis) {
            RecommendationBasis.PURCHASED_CATEGORY -> "내가 산 분류에서 요즘 많이 팔린 상품입니다"
            RecommendationBasis.POPULAR -> "아직 구매 이력이 없어 전체 인기상품을 보여 드립니다"
        }

    fun productCount(count: Int): String = "상품 ${Format.number(count.toLong())}개"

    fun placement(placement: PromotionPlacement): String =
        when (placement) {
            PromotionPlacement.STRIP -> "알림 띠"
            PromotionPlacement.BANNER -> "배너"
        }

    fun status(status: DisplayStatus): String =
        when (status) {
            DisplayStatus.DRAFT -> "초안"
            DisplayStatus.PUBLISHED -> "공개"
            DisplayStatus.ENDED -> "종료"
        }

    fun endAction(status: DisplayStatus): String = if (status == DisplayStatus.DRAFT) "버리기" else "종료"

    fun problem(field: DisplayField): String =
        when (field) {
            DisplayField.TITLE -> "제목을 1~${DisplayRules.TITLE_MAX_LENGTH}자로 입력해 주세요"
            DisplayField.DESCRIPTION -> "설명을 ${DisplayRules.DESCRIPTION_MAX_LENGTH}자 안으로 입력해 주세요"
            DisplayField.IMAGE_URL -> "배너는 이미지 주소가 필요합니다. " + AdminText.imageUrlRule
            DisplayField.LINK_URL -> AdminText.imageUrlRule
            DisplayField.STARTS_AT -> "시작 시각을 입력해 주세요"
            DisplayField.ENDS_AT -> "끝 시각을 시작 시각보다 뒤로 입력해 주세요"
            DisplayField.DISPLAY_ORDER ->
                "노출 순서를 ${DisplayRules.DISPLAY_ORDER_MIN}~${DisplayRules.DISPLAY_ORDER_MAX} 사이의 숫자로 입력해 주세요"
            DisplayField.PRODUCTS -> exhibitionProductsRule
        }

    fun created(title: String): String = "\"$title\"을(를) 초안으로 만들었습니다"

    fun ended(title: String): String = "\"$title\"을(를) 종료했습니다"

    fun discarded(title: String): String = "\"$title\"을(를) 버렸습니다"
}
