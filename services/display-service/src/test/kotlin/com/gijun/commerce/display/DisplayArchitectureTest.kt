package com.gijun.commerce.display

import com.gijun.commerce.shared.testing.ServiceArchitectureSpec
import io.kotest.core.annotation.DisplayName

@DisplayName("전시 서비스 아키텍처")
class DisplayArchitectureTest : ServiceArchitectureSpec(module = "services/display-service", root = "com.gijun.commerce.display")
