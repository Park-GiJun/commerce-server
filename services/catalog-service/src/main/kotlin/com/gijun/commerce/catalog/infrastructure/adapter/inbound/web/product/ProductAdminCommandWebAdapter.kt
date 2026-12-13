package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product

import com.gijun.commerce.catalog.application.dto.command.PublishProductCommand
import com.gijun.commerce.catalog.application.port.inbound.CreateProductUseCase
import com.gijun.commerce.catalog.application.port.inbound.PublishProductUseCase
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product.dto.CreateProductRequest
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product.dto.CreateProductResponse
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product.dto.PublishProductResponse
import com.gijun.commerce.catalog.shared.web.common.USER_ID_HEADER
import com.gijun.commerce.catalog.shared.web.common.actorId
import com.gijun.commerce.catalog.shared.web.common.requestValue
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.shared.web.ApiResponse
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/admin/products", version = "1")
class ProductAdminCommandWebAdapter(
    private val createProductUseCase: CreateProductUseCase,
    private val publishProductUseCase: PublishProductUseCase,
) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    suspend fun createProduct(
        @RequestHeader(USER_ID_HEADER) userId: String,
        @RequestBody request: CreateProductRequest,
    ): ApiResponse<CreateProductResponse> =
        ApiResponse.ok(CreateProductResponse.from(createProductUseCase.createProduct(request.toCommand(actorId(userId)))))

    @PostMapping("/{productId}/publish")
    suspend fun publishProduct(
        @RequestHeader(USER_ID_HEADER) userId: String,
        @PathVariable productId: String,
    ): ApiResponse<PublishProductResponse> {
        val command = PublishProductCommand(requestValue("productId") { ProductId(productId) }, actorId(userId))
        return ApiResponse.ok(PublishProductResponse.from(publishProductUseCase.publishProduct(command)))
    }
}
