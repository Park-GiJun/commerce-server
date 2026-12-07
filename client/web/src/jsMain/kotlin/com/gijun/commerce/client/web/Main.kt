package com.gijun.commerce.client.web

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.web.page.AdminPage
import com.gijun.commerce.client.web.page.CartPage
import com.gijun.commerce.client.web.page.CheckoutPage
import com.gijun.commerce.client.web.page.ExhibitionPage
import com.gijun.commerce.client.web.page.LoginPage
import com.gijun.commerce.client.web.page.MainPage
import com.gijun.commerce.client.web.page.OrderDetailPage
import com.gijun.commerce.client.web.page.OrdersPage
import com.gijun.commerce.client.web.page.ProductPage
import com.gijun.commerce.client.web.page.ProductsPage
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.Shell
import com.gijun.commerce.client.web.ui.StateBlock
import org.jetbrains.compose.web.renderComposable

fun main() {
    Theme.start()
    Router.start()
    renderComposable(rootElementId = "root") {
        val route = Router.route
        Shell(route) { Page(route) }
    }
}

@Composable
private fun Page(route: Route) {
    if (route.requiresLogin && !Session.isSignedIn) {
        PageHeader("로그인이 필요합니다")
        Card {
            StateBlock("lock", "로그인한 뒤에 볼 수 있습니다", "장바구니와 주문 내역은 내 것만 보입니다.") {
                Button("로그인", ButtonVariant.Primary, icon = "log-in") { Router.goLogin() }
            }
        }
        return
    }
    if (route.requiresAdmin && !Session.isAdmin) {
        PageHeader(AdminText.ADMIN_ONLY_TITLE)
        Card {
            StateBlock("lock", AdminText.ADMIN_ONLY_TITLE, AdminText.ADMIN_ONLY_BODY) {
                Button("상품 목록", ButtonVariant.Primary, icon = "list") { Router.go(Route.PRODUCTS_URL) }
            }
        }
        return
    }
    when (route) {
        Route.Main -> MainPage()
        Route.Products -> ProductsPage(null)
        is Route.Exhibition -> ExhibitionPage(route.exhibitionId)
        is Route.Category -> ProductsPage(route.categoryId)
        is Route.Product -> ProductPage(route.productId)
        Route.Cart -> CartPage()
        Route.Checkout -> CheckoutPage()
        Route.Orders -> OrdersPage()
        is Route.Order -> OrderDetailPage(route.orderId)
        Route.Login -> LoginPage()
        is Route.Admin -> AdminPage(route.section)
        is Route.NotFound -> {
            PageHeader("없는 화면", route.path)
            Card {
                StateBlock("circle-help", "이 주소에는 화면이 없습니다", "주소를 다시 확인하거나 첫 화면에서 시작해 주세요.") {
                    Button("첫 화면", ButtonVariant.Primary, icon = "house") { Router.go(Route.MAIN_URL) }
                }
            }
        }
    }
}
