package com.gijun.commerce.shipping

import com.gijun.commerce.shared.testing.ServiceArchitectureSpec
import io.kotest.core.annotation.DisplayName

@DisplayName("배송 서비스 아키텍처")
class ShippingArchitectureTest : ServiceArchitectureSpec(module = "services/shipping-service", root = "com.gijun.commerce.shipping")
