package com.gijun.commerce.client.web.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.web.Router
import com.gijun.commerce.client.web.Session
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.toast
import kotlinx.browser.document
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Label
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.w3c.dom.HTMLElement

private const val EMAIL_ID = "login-email"
private const val EMAIL_ERROR_ID = "login-email-error"
private val EMAIL = Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")

@Composable
fun LoginPage() {
    var email by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }
    val shownError = emailError(email).takeIf { submitted }

    PageHeader("로그인", "장바구니와 주문 내역은 로그인한 뒤에 볼 수 있습니다.")
    Card(null, "login-card") {
        Form(attrs = {
            classes("login-form")
            attr("novalidate", "")
            onSubmit { event ->
                event.preventDefault()
                submitted = true
                if (emailError(email) != null) {
                    document.getElementById(EMAIL_ID).unsafeCast<HTMLElement?>()?.focus()
                    return@onSubmit
                }
                Session.signIn(email)
                toast("로그인했습니다", Tone.Success)
                Router.go(Route.PRODUCTS_URL)
            }
        }) {
            Div({ classes("ds-field") }) {
                Label(forId = EMAIL_ID, attrs = { classes("ds-field-label") }) { Text("이메일") }
                Input(InputType.Email) {
                    id(EMAIL_ID)
                    classes("ds-input")
                    attr("autocomplete", "username")
                    value(email)
                    onInput { email = it.value }
                    if (shownError != null) {
                        attr("aria-invalid", "true")
                        attr("aria-describedby", EMAIL_ERROR_ID)
                    }
                }
                if (shownError != null) {
                    Span({
                        id(EMAIL_ERROR_ID)
                        classes("ds-field-error")
                    }) { Text(shownError) }
                }
            }
            Button("로그인", ButtonVariant.Primary, block = true, submit = true)
            P({ classes("login-note") }) {
                Text("더미 로그인입니다. 이메일 형식만 보고 이 브라우저에 남깁니다. 비밀번호와 토큰은 gateway에 붙일 때 생깁니다.")
            }
        }
    }
}

private fun emailError(email: String): String? = if (EMAIL.matches(email.trim())) null else "이메일 형식으로 입력해 주세요"
