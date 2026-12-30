package com.gijun.commerce.client.web.shell

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.MenuItem
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.AuthText
import com.gijun.commerce.client.core.text.MeText
import com.gijun.commerce.client.core.text.NavText
import com.gijun.commerce.client.core.text.ShellText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.CartBadge
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.app.Session
import com.gijun.commerce.client.web.app.Theme
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Icon
import com.gijun.commerce.client.web.ui.IconButton
import org.jetbrains.compose.web.dom.A
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private const val NAV_ID = "top-nav"
private const val DESIGN_URL = "/design/index.html"
const val TOP_NAV = "shell-nav"
const val TOP_NAV_ITEM = "shell-nav-item"
const val MENU_BUTTON = "shell-menu-button"

@Composable
fun TopBar(
    route: Route,
    menuOpen: Boolean,
    onMenuToggle: () -> Unit,
    onMenuClose: () -> Unit,
    search: @Composable () -> Unit,
) {
    Div({ classes("shell-top-inner") }) {
        AppLink(Route.MAIN_URL, "shell-brand") {
            Icon("cpu", "shell-brand-mark")
            Span { Text(ShopText.NAME) }
        }
        Nav({
            id(NAV_ID)
            classes(TOP_NAV)
            if (menuOpen) classes("is-open")
            attr("aria-label", ShellText.MAIN_MENU)
            onClick { event -> if (event.target.asDynamic().closest("a") != null) onMenuClose() }
        }) {
            MenuItem.entries.filter { it.isVisibleTo(Session.role) }.forEach { item ->
                AppLink(item.url, TOP_NAV_ITEM, current = item.isActive(route)) {
                    Icon(item.iconName)
                    Span { Text(NavText.label(item)) }
                    if (item == MenuItem.CART) CartCount()
                }
            }
            if (Session.isSignedIn) {
                AppLink(Route.ME_URL, TOP_NAV_ITEM, "shell-nav-me", current = route == Route.Me) {
                    Icon("user")
                    Span { Text(MeText.TITLE) }
                }
            }
            A(href = DESIGN_URL, attrs = {
                classes(TOP_NAV_ITEM)
                attr("title", ShellText.DESIGN_TITLE)
            }) {
                Icon("workflow")
                Span { Text(ShellText.DESIGN) }
            }
        }
        search()
        Div({ classes("shell-tools") }) {
            Account(route)
            AppLink(
                Route.CART_URL,
                "ds-button",
                "ds-button-ghost",
                "ds-button-icon",
                "shell-cart-quick",
            ) {
                Icon("shopping-cart")
                Span({ classes("sr-only") }) { Text(NavText.label(MenuItem.CART)) }
                CartCount()
            }
            IconButton(
                icon = if (Theme.isDark) "sun" else "moon",
                label = if (Theme.isDark) ShellText.THEME_TO_LIGHT else ShellText.THEME_TO_DARK,
            ) { Theme.toggle() }
            IconButton(
                icon = if (menuOpen) "x" else "menu",
                label = if (menuOpen) ShellText.MENU_CLOSE else ShellText.MENU_OPEN,
                extraClass = MENU_BUTTON,
                expanded = menuOpen,
                controls = NAV_ID,
            ) { onMenuToggle() }
        }
    }
}

@Composable
private fun CartCount() {
    if (CartBadge.lineCount <= 0) return
    Span({ classes("ds-badge", "ds-badge-brand") }) {
        Text(CartBadge.lineCount.toString())
        Span({ classes("sr-only") }) { Text(ShellText.CART_COUNT_SUFFIX) }
    }
}

@Composable
private fun Account(route: Route) {
    val email = Session.email
    if (email == null) {
        Button(AuthText.LOGIN, ButtonVariant.Secondary, icon = "log-in", small = true) { Router.goLogin() }
        return
    }
    AppLink(Route.ME_URL, "shell-user", current = route == Route.Me) {
        Span({ classes("sr-only") }) { Text(MeText.TITLE + " ") }
        Text(email)
    }
    Button(ShellText.LOGOUT, ButtonVariant.Secondary, icon = "log-out", small = true) { Router.signOut() }
}

private val MenuItem.iconName: String
    get() =
        when (this) {
            MenuItem.PRODUCTS -> "package"
            MenuItem.CART -> "shopping-cart"
            MenuItem.ORDERS -> "receipt"
            MenuItem.ADMIN -> "settings"
        }
