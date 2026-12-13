package com.gijun.commerce.client.web.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.nav.MenuItem
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.CartBadge
import com.gijun.commerce.client.web.app.CategoryMenu
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.app.Session
import com.gijun.commerce.client.web.app.Theme
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Icon
import com.gijun.commerce.client.web.ui.IconButton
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
import org.w3c.dom.events.Event

private const val MAIN_ID = "main"
private const val NAV_ID = "top-nav"
private const val MENU_BUTTON = "shell-menu-button"
private const val DENSITY_BUYER = "comfortable"
private const val DENSITY_ADMIN = "compact"

@Composable
fun Shell(
    route: Route,
    barEnd: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    var entered by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var categoriesOpen by remember { mutableStateOf(false) }
    val email = Session.email
    val search = Router.search
    LaunchedEffect(route, search) {
        document.title = ShopText.pageTitle(route.title)
        menuOpen = false
        categoriesOpen = false
        if (entered) document.getElementById(MAIN_ID).unsafeCast<HTMLElement?>()?.focus()
        entered = true
    }
    LaunchedEffect(route, email) {
        CategoryMenu.refresh()
        CartBadge.refresh()
    }
    DisposableEffect(categoriesOpen) {
        val closeOutside: (Event) -> Unit = { event ->
            val inside = event.target.asDynamic().closest(".$CATEGORY_BAR")
            if (inside == null) categoriesOpen = false
        }
        if (categoriesOpen) document.addEventListener("click", closeOutside)
        onDispose { document.removeEventListener("click", closeOutside) }
    }

    Div({ classes("shell") }) {
        Header({
            classes("shell-top")
            onKeyDown { event ->
                if (event.key != "Escape") return@onKeyDown
                if (categoriesOpen) {
                    categoriesOpen = false
                    focusFirst(".$CATEGORY_BUTTON")
                } else if (menuOpen) {
                    menuOpen = false
                    focusFirst(".$MENU_BUTTON")
                }
            }
        }) {
            Div({ classes("shell-top-inner") }) {
                AppLink(Route.MAIN_URL, "shell-brand") {
                    Icon("cpu", "shell-brand-mark")
                    Span { Text(ShopText.NAME) }
                }
                Nav({
                    id(NAV_ID)
                    classes("shell-nav")
                    if (menuOpen) classes("is-open")
                    attr("aria-label", "주 메뉴")
                }) {
                    MenuItem.entries.filter { it.isVisibleTo(Session.role) }.forEach { item ->
                        AppLink(item.url, "shell-nav-item", current = item.isActive(route)) {
                            Icon(item.iconName)
                            Span { Text(item.label) }
                            if (item == MenuItem.CART && CartBadge.lineCount > 0) {
                                Span({ classes("ds-badge", "ds-badge-brand") }) {
                                    Text(CartBadge.lineCount.toString())
                                    Span({ classes("sr-only") }) { Text("가지 담김") }
                                }
                            }
                        }
                    }
                }
                SearchBox(search)
                Div({ classes("shell-tools") }) {
                    Account()
                    AppLink(
                        Route.CART_URL,
                        "ds-button",
                        "ds-button-ghost",
                        "ds-button-icon",
                        "shell-cart-quick",
                    ) {
                        Icon("shopping-cart")
                        Span({ classes("sr-only") }) { Text(MenuItem.CART.label) }
                        if (CartBadge.lineCount > 0) {
                            Span({ classes("ds-badge", "ds-badge-brand") }) {
                                Text(CartBadge.lineCount.toString())
                                Span({ classes("sr-only") }) { Text("가지 담김") }
                            }
                        }
                    }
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
            CategoryBar(route, categoriesOpen, { categoriesOpen = !categoriesOpen }, barEnd)
        }
        Main({
            id(MAIN_ID)
            classes("shell-main")
            attr("tabindex", "-1")
            attr("data-density", if (route is Route.Admin) DENSITY_ADMIN else DENSITY_BUYER)
        }) {
            Div({ classes("page") }) { content() }
        }
        Footer({ classes("shell-foot") }) {
            P({ classes("shell-note") }) {
                Text(ShopText.FOOT_NOTE)
            }
        }
    }
}

@Composable
private fun Account() {
    val email = Session.email
    if (email == null) {
        Button("로그인", ButtonVariant.Secondary, icon = "log-in", small = true) { Router.goLogin() }
        return
    }
    Span({
        classes("shell-user")
        attr("title", email)
    }) { Text(email) }
    Button("로그아웃", ButtonVariant.Secondary, icon = "log-out", small = true) {
        Session.signOut()
        Router.go(Route.MAIN_URL)
    }
}

private fun focusFirst(selector: String) {
    document.querySelector(selector).unsafeCast<HTMLElement?>()?.focus()
}

private val MenuItem.iconName: String
    get() =
        when (this) {
            MenuItem.PRODUCTS -> "package"
            MenuItem.CART -> "shopping-cart"
            MenuItem.ORDERS -> "receipt"
            MenuItem.ADMIN -> "settings"
        }
