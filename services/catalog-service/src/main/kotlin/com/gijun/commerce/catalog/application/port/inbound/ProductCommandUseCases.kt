package com.gijun.commerce.catalog.application.port.inbound

import com.gijun.commerce.catalog.application.dto.command.CreateProductCommand
import com.gijun.commerce.catalog.application.dto.command.PublishProductCommand
import com.gijun.commerce.catalog.application.dto.result.CreateProductResult
import com.gijun.commerce.catalog.application.dto.result.PublishProductResult

interface CreateProductUseCase {
    suspend fun createProduct(command: CreateProductCommand): CreateProductResult
}

interface PublishProductUseCase {
    suspend fun publishProduct(command: PublishProductCommand): PublishProductResult
}
