package com.gijun.commerce.payment

import com.gijun.commerce.shared.testing.ServiceArchitectureSpec
import io.kotest.core.annotation.DisplayName

@DisplayName("결제 서비스 아키텍처")
class PaymentArchitectureTest : ServiceArchitectureSpec(module = "services/payment-service", root = "com.gijun.commerce.payment")
