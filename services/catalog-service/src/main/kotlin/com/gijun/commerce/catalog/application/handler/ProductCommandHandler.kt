package com.gijun.commerce.catalog.application.handler

import com.gijun.commerce.catalog.application.dto.command.CreateProductCommand
import com.gijun.commerce.catalog.application.dto.result.CreateProductResult
import com.gijun.commerce.catalog.application.port.inbound.CreateProductUseCase
import com.gijun.commerce.catalog.application.port.outbound.persistence.CategoryCommandPersistencePort
import com.gijun.commerce.catalog.application.port.outbound.persistence.ProductCommandPersistencePort
import com.gijun.commerce.catalog.domain.category.exception.CategoryNotFoundException
import com.gijun.commerce.catalog.domain.product.model.ProductModel
import com.gijun.commerce.shared.application.port.outbound.TransactionPort
import java.time.Clock
import org.springframework.stereotype.Service

@Service
class ProductCommandHandler(
    private val transactions: TransactionPort,
    private val categories: CategoryCommandPersistencePort,
    private val products: ProductCommandPersistencePort,
    private val clock: Clock,
) : CreateProductUseCase {
    override suspend fun createProduct(command: CreateProductCommand): CreateProductResult =
        transactions.write {
            val category =
                categories.findByIdForShare(command.categoryId) ?: throw CategoryNotFoundException(command.categoryId.value)
            val product =
                ProductModel.create(
                    productId = products.nextProductId(),
                    category = category,
                    name = command.name,
                    description = command.description,
                    price = command.price,
                    imageUrl = command.imageUrl,
                    createdAt = clock.instant(),
                    createdBy = command.actorId,
                )
            products.insert(product)
            CreateProductResult.from(product)
        }
}
