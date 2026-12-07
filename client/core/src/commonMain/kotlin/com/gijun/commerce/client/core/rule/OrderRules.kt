package com.gijun.commerce.client.core.rule

import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.model.ShippingAddress

object OrderRules {
    fun isSettling(status: OrderStatus): Boolean = status == OrderStatus.PENDING

    fun canCancel(status: OrderStatus): Boolean = status == OrderStatus.AWAITING_PAYMENT

    fun canPay(
        order: Order,
        nowMillis: Long,
    ): Boolean {
        val deadline = order.paymentDeadlineMillis ?: return false
        return order.status == OrderStatus.AWAITING_PAYMENT && PaymentWindow.isOpen(nowMillis, deadline)
    }

    fun isOverdue(
        order: Order,
        nowMillis: Long,
    ): Boolean {
        val deadline = order.paymentDeadlineMillis ?: return false
        return order.status == OrderStatus.AWAITING_PAYMENT && !PaymentWindow.isOpen(nowMillis, deadline)
    }

    fun hasShipment(status: OrderStatus): Boolean =
        status == OrderStatus.PAID || status == OrderStatus.SHIPPED || status == OrderStatus.DELIVERED
}

enum class AddressField {
    RECIPIENT_NAME,
    RECIPIENT_PHONE,
    ADDRESS,
}

object AddressRules {
    fun trimmed(address: ShippingAddress): ShippingAddress =
        ShippingAddress(address.recipientName.trim(), address.recipientPhone.trim(), address.address.trim())

    fun missing(address: ShippingAddress): List<AddressField> {
        val clean = trimmed(address)
        return listOfNotNull(
            AddressField.RECIPIENT_NAME.takeIf { clean.recipientName.isEmpty() },
            AddressField.RECIPIENT_PHONE.takeIf { clean.recipientPhone.isEmpty() },
            AddressField.ADDRESS.takeIf { clean.address.isEmpty() },
        )
    }
}

enum class StepState {
    DONE,
    CURRENT,
    TODO,
    STOPPED,
}

data class ProgressStep<T>(
    val at: T,
    val state: StepState,
)

object OrderProgress {
    private val PATH =
        listOf(
            OrderStatus.PENDING,
            OrderStatus.AWAITING_PAYMENT,
            OrderStatus.PAID,
            OrderStatus.SHIPPED,
            OrderStatus.DELIVERED,
        )

    fun steps(status: OrderStatus): List<ProgressStep<OrderStatus>> =
        when (status) {
            OrderStatus.REJECTED -> stopped(listOf(OrderStatus.PENDING), status)
            OrderStatus.CANCELLED -> stopped(listOf(OrderStatus.PENDING, OrderStatus.AWAITING_PAYMENT), status)
            else -> along(PATH, status)
        }

    fun <T> along(
        path: List<T>,
        current: T,
    ): List<ProgressStep<T>> {
        val at = path.indexOf(current)
        val last = path.size - 1
        return path.mapIndexed { index, step ->
            val state =
                when {
                    index < at || (index == at && at == last) -> StepState.DONE
                    index == at -> StepState.CURRENT
                    else -> StepState.TODO
                }
            ProgressStep(step, state)
        }
    }

    private fun stopped(
        passed: List<OrderStatus>,
        end: OrderStatus,
    ): List<ProgressStep<OrderStatus>> = passed.map { ProgressStep(it, StepState.DONE) } + ProgressStep(end, StepState.STOPPED)
}
