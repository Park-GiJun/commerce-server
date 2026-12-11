package com.gijun.commerce.catalog.application.port.inbound

import com.gijun.commerce.catalog.application.dto.command.CreateProductCommand
import com.gijun.commerce.catalog.application.dto.result.CreateProductResult

interface CreateProductUseCase {
    suspend fun createProduct(command: CreateProductCommand): CreateProductResult
}
