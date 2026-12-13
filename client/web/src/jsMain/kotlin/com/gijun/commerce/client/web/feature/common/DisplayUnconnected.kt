package com.gijun.commerce.client.web.feature.common

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.StateBlock
import org.jetbrains.compose.web.dom.Div

@Composable
fun DisplayUnconnected(
    body: String,
    toProducts: Boolean = true,
    title: String = DisplayText.UNCONNECTED_TITLE,
) {
    Card {
        Div({ attr("role", "status") }) {
            StateBlock("plug", title, body) {
                if (toProducts) Button(ShopText.ALL_PRODUCTS, ButtonVariant.Primary, icon = "package") { Router.go(Route.PRODUCTS_URL) }
            }
        }
    }
}
