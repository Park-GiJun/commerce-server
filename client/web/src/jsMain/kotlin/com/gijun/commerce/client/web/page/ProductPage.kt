package com.gijun.commerce.client.web.page

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.web.Backend
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.rememberLoad
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

@Composable
fun ProductPage(productId: String) {
    val product = rememberLoad(productId) { Backend.api.product(productId) }
    LoadView(product, "상품을 불러오는 중") { found ->
        PageHeader(found.name, found.productId)
        Card(Format.won(found.price)) {
            P { Text(found.description) }
        }
    }
}
