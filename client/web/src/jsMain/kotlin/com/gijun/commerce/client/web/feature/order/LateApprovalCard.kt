package com.gijun.commerce.client.web.feature.order

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.text.PaymentText
import com.gijun.commerce.client.web.ui.Icon
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Text

@Composable
fun LateApprovalCard() {
    val note = PaymentText.lateApproval
    Section({
        classes("card", "order-note", "is-warning")
        attr("role", "status")
    }) {
        Icon("triangle-alert", "ds-icon-xl", "order-note-icon")
        Div({ classes("order-note-text") }) {
            H2({ classes("order-note-title") }) { Text(note.headline) }
            P({ classes("order-note-detail") }) { Text(note.detail) }
        }
    }
}
