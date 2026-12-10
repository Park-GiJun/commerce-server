package com.gijun.commerce.user

import com.gijun.commerce.shared.testing.ServiceArchitectureSpec
import io.kotest.core.annotation.DisplayName

@DisplayName("회원 서비스 아키텍처")
class UserArchitectureTest : ServiceArchitectureSpec(module = "services/user-service", root = "com.gijun.commerce.user")
