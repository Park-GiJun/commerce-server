package com.gijun.commerce.client.web.feature.catalog

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.CategoryMenu
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.common.Breadcrumb
import com.gijun.commerce.client.web.feature.common.Crumb
import com.gijun.commerce.client.web.feature.common.Price
import com.gijun.commerce.client.web.feature.common.ShippingFeeMark
import com.gijun.commerce.client.web.feature.common.Thumb
import com.gijun.commerce.client.web.feature.common.categoryCrumbs
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.rememberLoad
import com.gijun.commerce.client.web.ui.rememberRetry
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

@Composable
fun ProductPage(productId: String) {
    val retry = rememberRetry()
    val product = rememberLoad(productId, retry.turn) { Backend.api.product(productId) }
    val gone = ((product as? Load.Failed)?.cause as? ApiException)?.errorCode == ApiErrorCode.PRODUCT_NOT_FOUND
    if (gone) {
        Breadcrumb(listOf(Crumb(ShopText.PRODUCT)))
        PageHeader(ShopText.PRODUCT)
        Card {
            StateBlock("package", ShopText.PRODUCT_GONE_TITLE, ShopText.PRODUCT_GONE_BODY) {
                Button(ShopText.ALL_PRODUCTS, ButtonVariant.Primary, icon = "package") { Router.go(Route.PRODUCTS_URL) }
            }
        }
        return
    }
    LoadView(product, ShopText.LOADING_PRODUCT, retry::again) { found ->
        Breadcrumb(categoryCrumbs(CategoryTree.path(CategoryMenu.tree, found.categoryId), found.name))
        Div({ classes("product-detail") }) {
            Thumb(found.imageUrl, "product-image")
            ProductHead(found)
            BuyBox(found)
            Card(ShopText.GUIDE, "product-guide") {
                Ul({ classes("guide-list") }) {
                    Li { Text(SalesText.shippingRule) }
                    Li { Text(SalesText.cartLimits) }
                    Li { Text(SalesText.paymentWindow) }
                }
            }
        }
    }
}

@Composable
private fun ProductHead(product: Product) {
    Section({ classes("card", "product-head") }) {
        H1({ classes("product-name") }) { Text(product.name) }
        Div({ classes("product-summary") }) {
            Price(product.price, "price-lg")
            ShippingFeeMark(product.price)
        }
        P({ classes("product-description") }) { Text(product.description) }
        P({ classes("product-number") }) { Text(ShopText.productNumber(product.productId)) }
    }
}
