package com.gijun.commerce.cart

import com.gijun.commerce.shared.testing.ServiceArchitectureSpec
import io.kotest.core.annotation.DisplayName

@DisplayName("장바구니 서비스 아키텍처")
class CartArchitectureTest : ServiceArchitectureSpec(module = "services/cart-service", root = "com.gijun.commerce.cart")
