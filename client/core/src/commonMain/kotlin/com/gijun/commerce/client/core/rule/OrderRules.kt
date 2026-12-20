package com.gijun.commerce.client.core.rule

import com.gijun.commerce.client.contract.CancelReason
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.contract.PaymentStatus
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.model.Payment
import com.gijun.commerce.client.core.model.ShippingAddress

enum class OrderTone {
    INFO,
    WARNING,
    DANGER,
    SUCCESS,
    BRAND,
    NEUTRAL,
}

enum class OrderPhase(
    val tone: OrderTone,
) {
    SETTLING(OrderTone.INFO),
    REJECTED(OrderTone.DANGER),
    AWAITING_PAYMENT(OrderTone.WARNING),
    OVERDUE(OrderTone.DANGER),
    CANCELLED(OrderTone.NEUTRAL),
    EXPIRED(OrderTone.NEUTRAL),
    PAID(OrderTone.BRAND),
    SHIPPED(OrderTone.BRAND),
    DELIVERED(OrderTone.SUCCESS),
}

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

    fun isExpiryDue(
        order: Order,
        nowMillis: Long,
    ): Boolean {
        val deadline = order.paymentDeadlineMillis ?: return false
        return order.status == OrderStatus.AWAITING_PAYMENT && PaymentWindow.isExpired(nowMillis, deadline)
    }

    fun phase(
        order: Order,
        nowMillis: Long,
    ): OrderPhase =
        when (order.status) {
            OrderStatus.PENDING -> OrderPhase.SETTLING
            OrderStatus.REJECTED -> OrderPhase.REJECTED
            OrderStatus.AWAITING_PAYMENT -> if (isOverdue(order, nowMillis)) OrderPhase.OVERDUE else OrderPhase.AWAITING_PAYMENT
            OrderStatus.CANCELLED -> if (order.cancelReason == CancelReason.PAYMENT_EXPIRED) OrderPhase.EXPIRED else OrderPhase.CANCELLED
            OrderStatus.PAID -> OrderPhase.PAID
            OrderStatus.SHIPPED -> OrderPhase.SHIPPED
            OrderStatus.DELIVERED -> OrderPhase.DELIVERED
        }

    fun hasShipment(status: OrderStatus): Boolean =
        status == OrderStatus.PAID || status == OrderStatus.SHIPPED || status == OrderStatus.DELIVERED

    fun isLateApproval(
        status: OrderStatus,
        payments: List<Payment>,
    ): Boolean = status == OrderStatus.CANCELLED && payments.any { it.status == PaymentStatus.APPROVED }
}

enum class AddressField {
    RECIPIENT_NAME,
    RECIPIENT_PHONE,
    ADDRESS,
}

object AddressRules {
    fun trimmed(address: ShippingAddress): ShippingAddress =
        ShippingAddress(address.recipientName.trim(), address.recipientPhone.trim(), address.address.trim())

    fun problems(address: ShippingAddress): Map<AddressField, AddressProblem> {
        val clean = trimmed(address)
        return listOfNotNull(
            problem(clean.recipientName, CommerceRules::isRecipientName)?.let { AddressField.RECIPIENT_NAME to it },
            problem(clean.recipientPhone, CommerceRules::isRecipientPhone)?.let { AddressField.RECIPIENT_PHONE to it },
            problem(clean.address, CommerceRules::isAddress)?.let { AddressField.ADDRESS to it },
        ).toMap()
    }

    private fun problem(
        trimmed: String,
        accepts: (String) -> Boolean,
    ): AddressProblem? =
        when {
            trimmed.isEmpty() -> AddressProblem.MISSING
            !accepts(trimmed) -> AddressProblem.INVALID
            else -> null
        }
}

enum class AddressProblem {
    MISSING,
    INVALID,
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
