package com.gijun.commerce.client.web.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.nav.ListParams
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.ShellText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.ui.Icon
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button as HtmlButton
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Input

@Composable
fun SearchBox(search: String) {
    val params = ListParams.parse(search)
    var text by remember(search) { mutableStateOf(params.q.orEmpty()) }
    Form(attrs = {
        classes("shell-search")
        attr("role", "search")
        onSubmit { event ->
            event.preventDefault()
            Router.go(Route.PRODUCTS_URL + ListParams.of(text, params.sort).toSearch())
        }
    }) {
        Input(InputType.Search) {
            classes("ds-input", "shell-search-input")
            attr("aria-label", ShopText.SEARCH_LABEL)
            attr("placeholder", ShopText.SEARCH_PLACEHOLDER)
            attr("maxlength", CommerceRules.SEARCH_QUERY_MAX_LENGTH.toString())
            attr("autocomplete", "off")
            value(text)
            onInput { text = it.value }
        }
        HtmlButton({
            classes("ds-button", "ds-button-icon", "shell-search-button")
            type(ButtonType.Submit)
            attr("aria-label", ShellText.SEARCH)
        }) { Icon("search") }
    }
}
