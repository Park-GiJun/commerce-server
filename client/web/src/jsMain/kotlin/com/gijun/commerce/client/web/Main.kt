package com.gijun.commerce.client.web

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.app.Session
import com.gijun.commerce.client.web.app.Theme
import com.gijun.commerce.client.web.feature.admin.AdminPage
import com.gijun.commerce.client.web.feature.auth.LoginPage
import com.gijun.commerce.client.web.feature.cart.CartPage
import com.gijun.commerce.client.web.feature.catalog.ProductPage
import com.gijun.commerce.client.web.feature.catalog.ProductsPage
import com.gijun.commerce.client.web.feature.checkout.CheckoutPage
import com.gijun.commerce.client.web.feature.display.ExhibitionPage
import com.gijun.commerce.client.web.feature.display.MainPage
import com.gijun.commerce.client.web.feature.display.PopularTicker
import com.gijun.commerce.client.web.feature.order.OrderDetailPage
import com.gijun.commerce.client.web.feature.order.OrdersPage
import com.gijun.commerce.client.web.feature.support.FaqPage
import com.gijun.commerce.client.web.feature.support.NoticePage
import com.gijun.commerce.client.web.feature.support.NoticesPage
import com.gijun.commerce.client.web.feature.support.SupportPage
import com.gijun.commerce.client.web.shell.Shell
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock
import org.jetbrains.compose.web.renderComposable

fun main() {
    Theme.start()
    Router.start()
    renderComposable(rootElementId = "root") {
        val route = Router.route
        Shell(route, barEnd = { if (route !is Route.Admin) PopularTicker(route) }) { Page(route) }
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
        Route.Notices -> NoticesPage()
        is Route.Notice -> NoticePage(route.noticeId)
        Route.Faq -> FaqPage()
        Route.Support -> SupportPage()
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
