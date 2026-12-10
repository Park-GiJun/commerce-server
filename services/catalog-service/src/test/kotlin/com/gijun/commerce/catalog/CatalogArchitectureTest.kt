package com.gijun.commerce.catalog

import com.gijun.commerce.shared.testing.ServiceArchitectureSpec
import io.kotest.core.annotation.DisplayName

@DisplayName("카탈로그 서비스 아키텍처")
class CatalogArchitectureTest : ServiceArchitectureSpec(module = "services/catalog-service", root = "com.gijun.commerce.catalog")
