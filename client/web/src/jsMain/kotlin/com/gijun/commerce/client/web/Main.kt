package com.gijun.commerce.client.web

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.AuthText
import com.gijun.commerce.client.core.text.ShellText
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.app.Session
import com.gijun.commerce.client.web.app.Theme
import com.gijun.commerce.client.web.feature.admin.AdminPage
import com.gijun.commerce.client.web.feature.auth.LoginPage
import com.gijun.commerce.client.web.feature.auth.SignupPage
import com.gijun.commerce.client.web.feature.cart.CartPage
import com.gijun.commerce.client.web.feature.catalog.ProductPage
import com.gijun.commerce.client.web.feature.catalog.ProductsPage
import com.gijun.commerce.client.web.feature.checkout.CheckoutPage
import com.gijun.commerce.client.web.feature.display.ExhibitionPage
import com.gijun.commerce.client.web.feature.display.ExhibitionsPage
import com.gijun.commerce.client.web.feature.display.MainPage
import com.gijun.commerce.client.web.feature.display.PopularTicker
import com.gijun.commerce.client.web.feature.display.RankingsPage
import com.gijun.commerce.client.web.feature.display.RecommendationsPage
import com.gijun.commerce.client.web.feature.member.MePage
import com.gijun.commerce.client.web.feature.order.OrderDetailPage
import com.gijun.commerce.client.web.feature.order.OrdersPage
import com.gijun.commerce.client.web.feature.support.FaqPage
import com.gijun.commerce.client.web.feature.support.NoticePage
import com.gijun.commerce.client.web.feature.support.NoticesPage
import com.gijun.commerce.client.web.feature.support.PrivacyPage
import com.gijun.commerce.client.web.feature.support.SupportPage
import com.gijun.commerce.client.web.feature.support.TermsPage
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
        Shell(route, barEnd = { if (route !is Route.Admin) PopularTicker(route == Route.Main) }) { Page(route) }
    }
}

@Composable
private fun Page(route: Route) {
    if (route.requiresLogin && !Session.isSignedIn) {
        PageHeader(ShellText.LOGIN_REQUIRED_TITLE)
        Card {
            StateBlock("lock", ShellText.LOGIN_REQUIRED_HEADLINE, ShellText.LOGIN_REQUIRED_BODY) {
                Button(AuthText.LOGIN, ButtonVariant.Primary, icon = "log-in") { Router.goLogin() }
            }
        }
        return
    }
    if (route.requiresAdmin && !Session.isAdmin) {
        PageHeader(AdminText.ADMIN_ONLY_TITLE)
        Card {
            StateBlock("lock", AdminText.ADMIN_ONLY_TITLE, AdminText.ADMIN_ONLY_BODY) {
                Button(ShellText.GO_PRODUCTS, ButtonVariant.Primary, icon = "list") { Router.go(Route.PRODUCTS_URL) }
            }
        }
        return
    }
    when (route) {
        Route.Main -> MainPage()
        Route.Rankings -> RankingsPage()
        Route.Recommendations -> RecommendationsPage()
        Route.Exhibitions -> ExhibitionsPage()
        is Route.Exhibition -> ExhibitionPage(route.exhibitionId)
        Route.Products, is Route.Category -> ProductsPage((route as? Route.Category)?.categoryId)
        is Route.Product -> ProductPage(route.productId)
        Route.Cart -> CartPage()
        Route.Checkout -> CheckoutPage()
        Route.Orders -> OrdersPage()
        is Route.Order -> OrderDetailPage(route.orderId)
        Route.Login -> LoginPage()
        Route.Signup -> SignupPage()
        Route.Me -> MePage()
        Route.Notices -> NoticesPage()
        is Route.Notice -> NoticePage(route.noticeId)
        Route.Faq -> FaqPage()
        Route.Support -> SupportPage()
        Route.Terms -> TermsPage()
        Route.Privacy -> PrivacyPage()
        is Route.Admin -> AdminPage(route.section)
        is Route.NotFound -> {
            PageHeader(ShellText.NOT_FOUND_TITLE, route.path)
            Card {
                StateBlock("circle-help", ShellText.NOT_FOUND_HEADLINE, ShellText.NOT_FOUND_BODY) {
                    Button(ShellText.GO_MAIN, ButtonVariant.Primary, icon = "house") { Router.go(Route.MAIN_URL) }
                }
            }
        }
    }
}
