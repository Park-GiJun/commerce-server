package com.gijun.commerce.client.core.text

import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.ProductSort
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.rule.OrderAmounts

object SalesText {
    const val FREE_SHIPPING = "무료 배송"
    const val ITEMS_AMOUNT = "상품 금액"
    const val SHIPPING_FEE = "배송비"
    const val TOTAL_AMOUNT = "결제 금액"
    const val BROWSE_PRODUCTS = "상품 보러 가기"
    const val QUANTITY_DECREASE = "수량 줄이기"
    const val QUANTITY_INCREASE = "수량 늘리기"

    val shippingRule: String =
        "주문 상품 금액이 ${Format.won(CommerceRules.FREE_SHIPPING_THRESHOLD)} 이상이면 배송비가 없고, " +
            "아니면 ${Format.won(CommerceRules.SHIPPING_FEE)}입니다"

    val cartLimits: String =
        "상품당 한 줄, 수량 ${CommerceRules.CART_QUANTITY_MIN}~${CommerceRules.CART_QUANTITY_MAX}개, " +
            "${CommerceRules.CART_LINE_LIMIT}줄까지 담습니다"

    val quantityRange: String =
        "수량은 ${CommerceRules.CART_QUANTITY_MIN}~${CommerceRules.CART_QUANTITY_MAX} 사이로 입력해 주세요"

    val paymentWindow: String =
        "주문한 뒤 ${CommerceRules.PAYMENT_WINDOW_MINUTES}분 안에 결제하지 않으면 주문이 만료됩니다"

    const val ORDER_WHOLE_CART = "장바구니에 담은 상품 전체를 한 번에 주문합니다"

    val orderSteps: String =
        "주문하면 먼저 재고를 잡습니다. 재고가 잡힌 뒤 ${CommerceRules.PAYMENT_WINDOW_MINUTES}분 안에 결제해 주세요"

    val amountLimit: String =
        "한 주문의 결제 금액은 ${Format.won(CommerceRules.ORDER_AMOUNT_LIMIT)}을 넘을 수 없습니다. 수량을 줄여 주세요"

    fun shippingFee(itemsAmount: Long): String {
        val fee = OrderAmounts.shippingFee(itemsAmount)
        return if (fee == 0L) FREE_SHIPPING else "$SHIPPING_FEE ${Format.won(fee)}"
    }

    fun untilFreeShipping(itemsAmount: Long): String {
        val remaining = OrderAmounts.untilFreeShipping(itemsAmount)
        return if (remaining == 0L) "배송비가 없는 주문입니다" else "${Format.won(remaining)}을 더 담으면 배송비가 없습니다"
    }

    fun freeShippingHint(amounts: OrderAmounts): String? =
        if (amounts.shippingFee == 0L) null else untilFreeShipping(amounts.itemsAmount)

    const val REMOVED_FROM_CART = "장바구니에서 뺐습니다"

    fun lineCount(count: Int): String = "$count / ${CommerceRules.CART_LINE_LIMIT}줄"

    fun added(
        quantity: Long,
        capped: Boolean,
    ): String =
        if (capped) {
            "한 상품은 ${CommerceRules.CART_QUANTITY_MAX}개까지 담을 수 있어 ${quantity}개로 맞췄습니다"
        } else {
            "장바구니에 담았습니다. 이 상품은 지금 ${quantity}개입니다"
        }
}

object ProductSortText {
    fun of(sort: ProductSort): String =
        when (sort) {
            ProductSort.LATEST -> "최신순"
            ProductSort.PRICE_ASC -> "낮은 가격순"
            ProductSort.PRICE_DESC -> "높은 가격순"
        }
}
