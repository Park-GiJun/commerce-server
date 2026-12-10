package com.gijun.commerce.inventory

import com.gijun.commerce.shared.testing.ServiceArchitectureSpec
import io.kotest.core.annotation.DisplayName

@DisplayName("재고 서비스 아키텍처")
class InventoryArchitectureTest : ServiceArchitectureSpec(module = "services/inventory-service", root = "com.gijun.commerce.inventory")
