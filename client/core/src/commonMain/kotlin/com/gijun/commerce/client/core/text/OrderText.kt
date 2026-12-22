package com.gijun.commerce.client.core.text

import com.gijun.commerce.client.contract.CancelReason
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.contract.PaymentDeclineReason
import com.gijun.commerce.client.contract.PaymentStatus
import com.gijun.commerce.client.contract.ReservationRejectReason
import com.gijun.commerce.client.contract.ShipmentStatus
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.model.Shortage
import com.gijun.commerce.client.core.rule.AddressField
import com.gijun.commerce.client.core.rule.AddressProblem
import com.gijun.commerce.client.core.rule.OrderPhase
import com.gijun.commerce.client.core.rule.OrderRules
import com.gijun.commerce.client.core.rule.PaymentWindow
import com.gijun.commerce.client.core.rule.SettlingWait
import com.gijun.commerce.client.core.rule.StepState

data class StatusNote(
    val headline: String,
    val detail: String,
)

object OrderText {
    const val ALL = "전체"
    const val LIST_TITLE = "주문 내역"
    const val LIST_LEAD = "주문 상태 · 결제 · 배송을 봅니다."
    const val LIST_LOADING = "주문 내역을 불러오는 중"
    const val FILTER_LABEL = "주문 상태로 좁히기"
    const val MORE = "더 보기"
    const val DETAIL_TITLE = "주문 상세"
    const val DETAIL_LOADING = "주문을 불러오는 중"
    const val REFRESH = "새로 고침"
    const val PROGRESS = "주문 진행"
    const val LINES_TITLE = "주문 상품"
    const val INFO_TITLE = "주문 정보"
    const val ORDER_ID = "주문 번호"
    const val CART_KEPT = "장바구니는 그대로 남아 있습니다."
    private const val STOCK_RELEASED = "잡아 둔 재고는 풀렸습니다. 다시 사려면 새로 주문해 주세요."

    fun status(status: OrderStatus): String =
        when (status) {
            OrderStatus.PENDING -> "재고 확인 중"
            OrderStatus.REJECTED -> "주문 거절"
            OrderStatus.AWAITING_PAYMENT -> "결제 대기"
            OrderStatus.CANCELLED -> "주문 취소"
            OrderStatus.PAID -> "결제 완료"
            OrderStatus.SHIPPED -> "배송 중"
            OrderStatus.DELIVERED -> "배송 완료"
        }

    fun badge(phase: OrderPhase): String =
        when (phase) {
            OrderPhase.SETTLING -> status(OrderStatus.PENDING)
            OrderPhase.REJECTED -> status(OrderStatus.REJECTED)
            OrderPhase.AWAITING_PAYMENT -> status(OrderStatus.AWAITING_PAYMENT)
            OrderPhase.OVERDUE -> "결제 시한 지남"
            OrderPhase.CANCELLED -> status(OrderStatus.CANCELLED)
            OrderPhase.EXPIRED -> "주문 만료"
            OrderPhase.PAID -> status(OrderStatus.PAID)
            OrderPhase.SHIPPED -> status(OrderStatus.SHIPPED)
            OrderPhase.DELIVERED -> status(OrderStatus.DELIVERED)
        }

    const val CANCEL_TITLE = "주문 취소"
    const val CANCEL_MESSAGE = "이 주문을 취소할까요? 잡아 둔 재고가 풀리고 되돌릴 수 없습니다."
    const val CANCEL_CONFIRM = "주문 취소"
    const val CANCEL_BACK = "돌아가기"
    const val CANCELLED = "주문을 취소했습니다"
    const val EMPTY_FILTERED_BODY = "다른 상태를 골라 보세요."

    fun emptyFiltered(status: OrderStatus): String = "${status(status)} 상태의 주문이 없습니다"

    fun allSeen(count: Int): String = "주문 ${count}건을 모두 봤습니다"

    fun placedAt(dateTime: String): String = "$dateTime 주문"

    fun step(status: OrderStatus): String = if (status == OrderStatus.PENDING) "주문 접수" else status(status)

    fun stepState(state: StepState): String =
        when (state) {
            StepState.DONE -> "끝남"
            StepState.CURRENT -> "지금"
            StepState.TODO -> "아직"
            StepState.STOPPED -> "여기서 끝남"
        }

    fun linesSummary(order: Order): String {
        val first = order.lines.firstOrNull()?.productName ?: return "주문 상품 없음"
        val rest = order.lines.size - 1
        return if (rest == 0) first else "$first 외 ${rest}건"
    }

    fun note(
        order: Order,
        nowMillis: Long,
        waitedMillis: Long = 0L,
    ): StatusNote =
        when (order.status) {
            OrderStatus.PENDING ->
                if (SettlingWait.isSlow(waitedMillis)) {
                    StatusNote("재고 확인이 생각보다 오래 걸립니다", "이 화면을 떠나도 주문은 그대로 진행됩니다. 주문 내역에서 다시 확인할 수 있습니다.")
                } else {
                    StatusNote("재고를 확인하고 있습니다", "잠시만 기다려 주세요. 재고가 잡히면 바로 결제할 수 있습니다.")
                }
            OrderStatus.REJECTED -> rejected(order.rejectReason)
            OrderStatus.AWAITING_PAYMENT ->
                if (OrderRules.isOverdue(order, nowMillis)) {
                    StatusNote("결제 시한이 지났습니다", "이 주문은 곧 만료되고 잡아 둔 재고가 풀립니다. 바로 풀려면 주문을 취소해 주세요. 다시 사려면 새로 주문해 주세요.")
                } else {
                    StatusNote("재고를 잡았습니다. 결제해 주세요", SalesText.paymentWindow + ". 만료되면 잡아 둔 재고가 풀립니다.")
                }
            OrderStatus.CANCELLED -> cancelled(order.cancelReason)
            OrderStatus.PAID -> StatusNote("결제가 끝났습니다", "배송을 준비하고 있습니다. 출고되면 송장 번호가 붙습니다.")
            OrderStatus.SHIPPED -> StatusNote("상품이 출고됐습니다", "배송 조회에서 송장 번호를 볼 수 있습니다.")
            OrderStatus.DELIVERED -> StatusNote("배송이 끝났습니다", "주문한 상품을 모두 보냈습니다.")
        }

    const val SHORTAGES = "모자란 상품"

    fun shortage(
        shortage: Shortage,
        reason: ReservationRejectReason?,
    ): String =
        when (reason) {
            ReservationRejectReason.UNKNOWN_PRODUCT -> "아직 주문을 받을 수 없는 상품입니다"
            ReservationRejectReason.OUT_OF_STOCK, null ->
                if (shortage.available == 0L) {
                    "${shortage.requested}개를 주문했지만 재고가 없었습니다"
                } else {
                    "${shortage.requested}개를 주문했지만 재고가 ${shortage.available}개였습니다"
                }
        }

    private fun rejected(reason: ReservationRejectReason?): StatusNote =
        when (reason) {
            ReservationRejectReason.UNKNOWN_PRODUCT ->
                StatusNote("아직 주문을 받을 수 없는 상품이 있습니다", "잠시 뒤 다시 주문해 주세요. $CART_KEPT")
            ReservationRejectReason.OUT_OF_STOCK, null ->
                StatusNote("재고가 모자라 주문을 받지 못했습니다", "한 상품이라도 재고가 모자라면 주문 전체가 거절됩니다. $CART_KEPT")
        }

    private fun cancelled(reason: CancelReason?): StatusNote =
        when (reason) {
            CancelReason.PAYMENT_EXPIRED -> StatusNote("결제 시한이 지나 주문이 만료됐습니다", STOCK_RELEASED)
            CancelReason.USER_REQUESTED, null -> StatusNote("주문을 취소했습니다", STOCK_RELEASED)
        }
}

object PaymentText {
    const val CARD_MASK = "•••• "
    const val SECTION = "결제"
    const val FORM_LABEL = "카드 결제"
    const val CARD_NUMBER = "카드 번호"
    const val DEADLINE = "결제 시한"
    const val HISTORY_TITLE = "결제 내역"
    const val PAY = "결제하기"
    const val APPROVED = "결제가 승인됐습니다"
    const val OVERDUE = "결제 시한이 지나 결제할 수 없습니다"

    val lateApproval: StatusNote = StatusNote("주문이 취소된 뒤 결제가 승인되었습니다", "환불은 준비 중입니다.")

    val cardNumberRule: String = "카드 번호 ${CommerceRules.CARD_NUMBER_LENGTH}자리를 숫자로 입력해 주세요"

    val mockPgHint: String =
        "모의 결제입니다. 실제 카드 번호를 넣지 마세요. 끝 네 자리가 ${CommerceRules.CARD_SUFFIX_INSUFFICIENT_FUNDS} · " +
            "${CommerceRules.CARD_SUFFIX_CARD_EXPIRED}이면 거절되고 나머지는 승인됩니다"

    fun status(status: PaymentStatus): String =
        when (status) {
            PaymentStatus.APPROVED -> "승인"
            PaymentStatus.DECLINED -> "거절"
        }

    fun declineReason(reason: PaymentDeclineReason?): String =
        when (reason) {
            PaymentDeclineReason.INSUFFICIENT_FUNDS -> "잔액 부족"
            PaymentDeclineReason.CARD_EXPIRED -> "카드 유효기간 만료"
            null -> "사유 없음"
        }

    fun declined(reason: PaymentDeclineReason?): String =
        "결제가 거절됐습니다 (${declineReason(reason)}). 결제 시한 안에 다른 카드로 다시 결제할 수 있습니다"

    fun card(last4: String): String = CARD_MASK + last4

    fun remaining(millis: Long): String = "남은 시간 ${Format.countdown(millis)}"

    fun payWithin(
        nowMillis: Long,
        deadlineMillis: Long,
    ): String = "${PaymentWindow.remainingMinutes(nowMillis, deadlineMillis)}분 안에 결제해 주세요"

    fun payButton(amount: Long): String = "${Format.won(amount)} 결제하기"
}

object ShipmentText {
    const val TITLE = "배송 조회"
    const val PROGRESS = "배송 진행"
    const val TRACKING_NO = "송장 번호"
    const val NOT_YET = "아직"
    const val NO_TRACKING = "출고되면 붙습니다"
    const val PREPARING = "배송 정보를 준비하고 있습니다. 잠시 뒤 새로 고쳐 주세요."

    fun status(status: ShipmentStatus): String =
        when (status) {
            ShipmentStatus.READY -> "배송 준비 중"
            ShipmentStatus.SHIPPED -> "배송 중"
            ShipmentStatus.DELIVERED -> "배송 완료"
        }

    fun step(status: ShipmentStatus): String =
        when (status) {
            ShipmentStatus.READY -> "배송 준비"
            ShipmentStatus.SHIPPED -> "출고"
            ShipmentStatus.DELIVERED -> "배송 완료"
        }
}

object CheckoutText {
    const val TITLE = "주문서"
    const val LOADING = "주문할 상품을 불러오는 중"
    const val ADDRESS_TITLE = "배송지"

    fun label(field: AddressField): String =
        when (field) {
            AddressField.RECIPIENT_NAME -> "받는 사람"
            AddressField.RECIPIENT_PHONE -> "연락처"
            AddressField.ADDRESS -> "주소"
        }

    fun problem(
        field: AddressField,
        problem: AddressProblem,
    ): String =
        when (problem) {
            AddressProblem.MISSING -> missing(field)
            AddressProblem.INVALID -> rule(field)
        }

    fun rule(field: AddressField): String =
        when (field) {
            AddressField.RECIPIENT_NAME -> "받는 사람은 ${CommerceRules.RECIPIENT_NAME_MAX_LENGTH}자까지 입력할 수 있습니다"
            AddressField.RECIPIENT_PHONE ->
                "연락처는 숫자와 하이픈(-)만 ${CommerceRules.RECIPIENT_PHONE_MIN_LENGTH}~" +
                    "${CommerceRules.RECIPIENT_PHONE_MAX_LENGTH}자로 입력해 주세요"
            AddressField.ADDRESS -> "주소는 ${CommerceRules.ADDRESS_MAX_LENGTH}자까지 입력할 수 있습니다"
        }

    fun maxLength(field: AddressField): Int =
        when (field) {
            AddressField.RECIPIENT_NAME -> CommerceRules.RECIPIENT_NAME_MAX_LENGTH
            AddressField.RECIPIENT_PHONE -> CommerceRules.RECIPIENT_PHONE_MAX_LENGTH
            AddressField.ADDRESS -> CommerceRules.ADDRESS_MAX_LENGTH
        }

    private fun missing(field: AddressField): String =
        when (field) {
            AddressField.RECIPIENT_NAME -> "받는 사람을 입력해 주세요"
            AddressField.RECIPIENT_PHONE -> "연락처를 입력해 주세요"
            AddressField.ADDRESS -> "주소를 입력해 주세요"
        }

    fun orderButton(amount: Long): String = "${Format.won(amount)} 주문하기"
}
