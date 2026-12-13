package com.gijun.commerce.client.web.feature.support

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.text.SupportText
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.Field
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

@Composable
fun SupportContact() {
    Card(SupportText.CONTACT) {
        P({ classes("contact-note") }) { Text(SupportText.CONTACT_NOTE) }
        Div({ classes("field-list") }) {
            Field(SupportText.CONTACT_HOURS, SupportText.CONTACT_HOURS_VALUE)
            Field(SupportText.CONTACT_EMAIL, SupportText.CONTACT_EMAIL_VALUE)
            Field(SupportText.CONTACT_PHONE, SupportText.CONTACT_PHONE_VALUE)
            Field(SupportText.CONTACT_INQUIRY, SupportText.CONTACT_INQUIRY_VALUE)
        }
    }
}
