package com.gijun.commerce.catalog.application.dto.command

import com.gijun.commerce.catalog.domain.product.vo.ProductDescription
import com.gijun.commerce.catalog.domain.product.vo.ProductName
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.UserId

data class CreateProductCommand(
    val categoryId: CategoryId,
    val name: ProductName,
    val description: ProductDescription,
    val price: Money,
    val imageUrl: ImageUrl?,
    val actorId: UserId,
)

data class PublishProductCommand(
    val productId: ProductId,
    val actorId: UserId,
)
