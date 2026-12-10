package com.gijun.commerce.order

import com.gijun.commerce.shared.testing.ServiceArchitectureSpec
import io.kotest.core.annotation.DisplayName

@DisplayName("주문 서비스 아키텍처")
class OrderArchitectureTest : ServiceArchitectureSpec(module = "services/order-service", root = "com.gijun.commerce.order")
