package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.nav.MenuItem
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.web.Backend
import com.gijun.commerce.client.web.Router
import com.gijun.commerce.client.web.Session
import com.gijun.commerce.client.web.Theme
import kotlinx.browser.document
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Footer
import org.jetbrains.compose.web.dom.Header
import org.jetbrains.compose.web.dom.Main
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.w3c.dom.HTMLElement

private const val APP_NAME = "모의 커머스"
private const val MAIN_ID = "main"
private const val NAV_ID = "top-nav"
private const val MENU_BUTTON = "shell-menu-button"

@Composable
fun Shell(
    route: Route,
    content: @Composable () -> Unit,
) {
    var entered by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    LaunchedEffect(route) {
        document.title = "${route.title} · $APP_NAME 콘솔"
        menuOpen = false
        if (entered) document.getElementById(MAIN_ID).unsafeCast<HTMLElement?>()?.focus()
        entered = true
    }

    Div({ classes("shell") }) {
        Header({
            classes("shell-top")
            onKeyDown { event ->
                if (event.key == "Escape" && menuOpen) {
                    menuOpen = false
                    document.querySelector(".$MENU_BUTTON").unsafeCast<HTMLElement?>()?.focus()
                }
            }
        }) {
            Div({ classes("shell-top-inner") }) {
                AppLink(Route.PRODUCTS_URL, "shell-brand") {
                    Icon("store", "shell-brand-mark")
                    Span { Text(APP_NAME) }
                }
                Nav({
                    id(NAV_ID)
                    classes("shell-nav")
                    if (menuOpen) classes("is-open")
                    attr("aria-label", "주 메뉴")
                }) {
                    MenuItem.entries.forEach { item ->
                        AppLink(item.url, "shell-nav-item", current = item.isActive(route)) {
                            Icon(item.iconName)
                            Span { Text(item.label) }
                        }
                    }
                }
                Div({ classes("shell-tools") }) {
                    Account()
                    IconButton(
                        icon = if (Theme.isDark) "sun" else "moon",
                        label = if (Theme.isDark) "밝은 화면으로 바꾸기" else "어두운 화면으로 바꾸기",
                    ) { Theme.toggle() }
                    IconButton(
                        icon = if (menuOpen) "x" else "menu",
                        label = if (menuOpen) "메뉴 닫기" else "메뉴 열기",
                        extraClass = MENU_BUTTON,
                        expanded = menuOpen,
                        controls = NAV_ID,
                    ) { menuOpen = !menuOpen }
                }
            }
        }
        Main({
            id(MAIN_ID)
            classes("shell-main")
            attr("tabindex", "-1")
            attr("data-density", "compact")
        }) {
            Div({ classes("page") }) { content() }
        }
        if (Backend.DEMO_MODE) {
            Footer({ classes("shell-foot") }) {
                P({ classes("shell-note") }) {
                    Text("더미 백엔드로 동작합니다. 아직 상품 · 주문 데이터가 없습니다.")
                }
            }
        }
    }
}

@Composable
private fun Account() {
    val email = Session.email
    if (email == null) {
        Button("로그인", ButtonVariant.Primary, icon = "log-in", small = true) { Router.go(Route.LOGIN_URL) }
        return
    }
    Span({
        classes("shell-user")
        attr("title", email)
    }) { Text(email) }
    Button("로그아웃", ButtonVariant.Secondary, icon = "log-out", small = true) {
        Session.signOut()
        Router.go(Route.PRODUCTS_URL)
    }
}

private val MenuItem.iconName: String
    get() =
        when (this) {
            MenuItem.PRODUCTS -> "package"
            MenuItem.CART -> "shopping-cart"
            MenuItem.ORDERS -> "receipt"
            MenuItem.ADMIN -> "settings"
        }
