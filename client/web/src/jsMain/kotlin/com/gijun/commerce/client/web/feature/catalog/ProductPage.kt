package com.gijun.commerce.client.web.feature.catalog

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.CategoryMenu
import com.gijun.commerce.client.web.feature.common.Breadcrumb
import com.gijun.commerce.client.web.feature.common.Thumb
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.rememberLoad
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

@Composable
fun ProductPage(productId: String) {
    val product = rememberLoad(productId) { Backend.api.product(productId) }
    LoadView(product, "상품을 불러오는 중") { found ->
        Breadcrumb(CategoryTree.path(CategoryMenu.tree, found.categoryId), found.name)
        Div({ classes("product-detail") }) {
            Thumb(found.imageUrl, "product-image")
            Section({ classes("card", "product-head") }) {
                P({ classes("product-number") }) { Text("상품 번호 ${found.productId}") }
                H1({ classes("product-name") }) { Text(found.name) }
                P({ classes("product-description") }) { Text(found.description) }
            }
            BuyBox(found)
            Card("배송 · 주문 안내", "product-guide") {
                Ul({ classes("guide-list") }) {
                    Li { Text(SalesText.shippingRule) }
                    Li { Text(SalesText.cartLimits) }
                    Li { Text(SalesText.paymentWindow) }
                }
            }
        }
    }
}
