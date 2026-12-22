package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.ShellText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.CategoryMenu
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Icon
import com.gijun.commerce.client.web.ui.Spinner
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun Shortcuts() {
    val middles = CategoryMenu.tree.flatMap { it.children }
    val loading = CategoryMenu.load is Load.Loading
    Nav({
        classes("shortcuts")
        attr("aria-label", DisplayText.SHORTCUTS)
        if (loading) attr("aria-busy", "true")
    }) {
        AppLink(Route.PRODUCTS_URL, "shortcut", "is-all") {
            Icon("package")
            Span { Text(ShopText.ALL_PRODUCTS) }
        }
        middles.forEach { middle -> AppLink(Route.categoryUrl(middle.categoryId), "shortcut") { Span { Text(middle.name) } } }
        if (loading) Span({ classes("shortcut-state") }) { Spinner(ShellText.CATEGORIES_LOADING) }
    }
}
