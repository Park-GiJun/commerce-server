package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product.dto

import com.gijun.commerce.catalog.application.dto.command.CreateProductCommand
import com.gijun.commerce.catalog.application.dto.result.CreateProductResult
import com.gijun.commerce.catalog.application.dto.result.PublishProductResult
import com.gijun.commerce.catalog.domain.product.vo.ProductDescription
import com.gijun.commerce.catalog.domain.product.vo.ProductName
import com.gijun.commerce.catalog.shared.web.common.requestValue
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.UserId

data class CreateProductRequest(
    val categoryId: String? = null,
    val name: String? = null,
    val description: String? = null,
    val price: Long? = null,
    val imageUrl: String? = null,
) {
    fun toCommand(actorId: UserId): CreateProductCommand =
        CreateProductCommand(
            categoryId = requestValue("categoryId") { CategoryId(requireNotNull(categoryId) { "분류가 없다" }) },
            name = requestValue("name") { ProductName.of(requireNotNull(name) { "상품 이름이 없다" }) },
            description = requestValue("description") { ProductDescription.of(description.orEmpty()) },
            price =
                requestValue("price") {
                    Money(requireNotNull(price) { "가격이 없다" }).also { require(it > Money.ZERO) { "가격은 0보다 크다" } }
                },
            imageUrl = requestValue("imageUrl") { imageUrl?.let(::ImageUrl) },
            actorId = actorId,
        )
}

data class CreateProductResponse(
    val productId: String,
    val status: String,
) {
    companion object {
        fun from(result: CreateProductResult): CreateProductResponse = CreateProductResponse(result.productId.value, result.status.name)
    }
}

data class PublishProductResponse(
    val productId: String,
    val status: String,
) {
    companion object {
        fun from(result: PublishProductResult): PublishProductResponse = PublishProductResponse(result.productId.value, result.status.name)
    }
}
