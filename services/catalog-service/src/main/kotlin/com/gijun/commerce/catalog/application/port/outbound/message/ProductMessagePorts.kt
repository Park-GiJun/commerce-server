package com.gijun.commerce.catalog.application.port.outbound.message

import com.gijun.commerce.catalog.domain.product.model.ProductModel

interface ProductMessagePort {
    fun productPublished(product: ProductModel)
}
