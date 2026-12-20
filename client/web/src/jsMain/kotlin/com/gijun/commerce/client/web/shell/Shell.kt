package com.gijun.commerce.client.web.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.ShellText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.CartBadge
import com.gijun.commerce.client.web.app.CategoryMenu
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.app.Session
import com.gijun.commerce.client.web.platform.awaitNextFrame
import com.gijun.commerce.client.web.ui.dsObject
import kotlinx.browser.document
import kotlinx.browser.window
import org.jetbrains.compose.web.dom.A
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Header
import org.jetbrains.compose.web.dom.Main
import org.jetbrains.compose.web.dom.Text
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event

private const val MAIN_ID = "main"
private const val MENU_SCOPE = ".$TOP_NAV, .$MENU_BUTTON"
private const val NARROW = "(max-width: 768px)"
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
    val narrow = rememberNarrow()
    LaunchedEffect(route, search) {
        document.title = ShopText.pageTitle(route.title)
        menuOpen = false
        categoriesOpen = false
    }
    LaunchedEffect(route) {
        if (entered) focusMain(scroll = false)
        entered = true
    }
    LaunchedEffect(email) { CategoryMenu.refresh() }
    LaunchedEffect(route, email) { CartBadge.refresh() }
    LaunchedEffect(menuOpen) {
        if (!menuOpen) return@LaunchedEffect
        awaitNextFrame()
        focusFirst(".$TOP_NAV_ITEM")
    }
    DisposableEffect(menuOpen || categoriesOpen) {
        val closeOutside: (Event) -> Unit = { event ->
            val target = event.target.asDynamic()
            if (target.closest(CATEGORY_SCOPE) == null) categoriesOpen = false
            if (target.closest(MENU_SCOPE) == null) menuOpen = false
        }
        if (menuOpen || categoriesOpen) document.addEventListener("click", closeOutside)
        onDispose { document.removeEventListener("click", closeOutside) }
    }

    Div({ classes("shell") }) {
        A(href = "#$MAIN_ID", attrs = {
            classes("skip-link")
            onClick { event ->
                event.preventDefault()
                focusMain(scroll = true)
            }
        }) { Text(ShellText.SKIP_TO_MAIN) }
        Header({
            classes("shell-top")
            addEventListener("focusout") { event ->
                val next = event.nativeEvent.asDynamic().relatedTarget
                if (next != null) {
                    if (next.closest(CATEGORY_SCOPE) == null) categoriesOpen = false
                    if (next.closest(MENU_SCOPE) == null) menuOpen = false
                }
            }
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
            TopBar(route, menuOpen, { menuOpen = !menuOpen }, { menuOpen = false }) { if (!narrow) SearchBox(search) }
            CategoryBar(route, categoriesOpen, { categoriesOpen = !categoriesOpen }, { categoriesOpen = false }) { if (!narrow) barEnd() }
        }
        if (narrow) {
            Div({ classes("shell-sub") }) {
                SearchBox(search)
                barEnd()
            }
        }
        Main({
            id(MAIN_ID)
            classes("shell-main")
            attr("tabindex", "-1")
            attr("data-density", if (route is Route.Admin) DENSITY_ADMIN else DENSITY_BUYER)
        }) {
            Div({ classes("page") }) { content() }
        }
        ShellFoot(route)
    }
}

@Composable
private fun rememberNarrow(): Boolean {
    val query = remember { window.matchMedia(NARROW) }
    var narrow by remember { mutableStateOf(query.matches) }
    DisposableEffect(query) {
        val listener: (Event) -> Unit = { narrow = query.matches }
        query.asDynamic().addEventListener("change", listener)
        onDispose { query.asDynamic().removeEventListener("change", listener) }
    }
    return narrow
}

private fun focusMain(scroll: Boolean) {
    document.getElementById(MAIN_ID)?.asDynamic()?.focus(dsObject("preventScroll" to !scroll))
}

private fun focusFirst(selector: String) {
    document.querySelector(selector).unsafeCast<HTMLElement?>()?.focus()
}
