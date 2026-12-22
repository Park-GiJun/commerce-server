package com.gijun.commerce.client.web.feature.order

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.contract.PaymentStatus
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.model.Payment
import com.gijun.commerce.client.core.text.PaymentText
import com.gijun.commerce.client.web.platform.formatDateTime
import com.gijun.commerce.client.web.ui.Card
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

@Composable
fun PaymentsCard(payments: List<Payment>) {
    Card(PaymentText.HISTORY_TITLE) {
        Ul({ classes("payment-list") }) {
            payments.forEach { payment ->
                Li({ classes("payment-row") }) {
                    Span({ classes("payment-time") }) { Text(formatDateTime(payment.requestedAtMillis)) }
                    Span({ classes("payment-card") }) { Text(PaymentText.card(payment.cardLast4)) }
                    Span({ classes("payment-amount") }) { Text(Format.won(payment.amount)) }
                    Span({
                        classes("ds-badge", if (payment.status == PaymentStatus.APPROVED) "ds-badge-success" else "ds-badge-danger")
                    }) {
                        Text(
                            if (payment.status == PaymentStatus.APPROVED) {
                                PaymentText.status(payment.status)
                            } else {
                                "${PaymentText.status(payment.status)} · ${PaymentText.declineReason(payment.declineReason)}"
                            },
                        )
                    }
                }
            }
        }
    }
}
