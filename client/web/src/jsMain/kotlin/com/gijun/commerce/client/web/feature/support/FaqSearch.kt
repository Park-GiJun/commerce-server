package com.gijun.commerce.client.web.feature.support

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.nav.FaqParams
import com.gijun.commerce.client.core.rule.SupportRules
import com.gijun.commerce.client.core.text.SupportText
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Input

@Composable
fun FaqSearch(params: FaqParams) {
    var text by remember(params) { mutableStateOf(params.q.orEmpty()) }
    Form(attrs = {
        classes("faq-search")
        attr("role", "search")
        onSubmit { event ->
            event.preventDefault()
            Router.go(FaqParams.of(params.category, text).toUrl())
        }
    }) {
        Input(InputType.Search) {
            classes("ds-input")
            attr("aria-label", SupportText.FAQ_SEARCH_LABEL)
            attr("placeholder", SupportText.FAQ_SEARCH_PLACEHOLDER)
            attr("maxlength", SupportRules.FAQ_QUERY_MAX_LENGTH.toString())
            attr("autocomplete", "off")
            value(text)
            onInput { text = it.value }
        }
        Button(SupportText.FAQ_SEARCH_BUTTON, ButtonVariant.Primary, icon = "search", submit = true)
    }
}
