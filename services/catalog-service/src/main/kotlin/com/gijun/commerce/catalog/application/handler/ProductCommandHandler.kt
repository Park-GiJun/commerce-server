package com.gijun.commerce.catalog.application.handler

import com.gijun.commerce.catalog.application.dto.command.CreateProductCommand
import com.gijun.commerce.catalog.application.dto.command.PublishProductCommand
import com.gijun.commerce.catalog.application.dto.result.CreateProductResult
import com.gijun.commerce.catalog.application.dto.result.PublishProductResult
import com.gijun.commerce.catalog.application.port.inbound.CreateProductUseCase
import com.gijun.commerce.catalog.application.port.inbound.PublishProductUseCase
import com.gijun.commerce.catalog.application.port.outbound.message.ProductMessagePort
import com.gijun.commerce.catalog.application.port.outbound.persistence.CategoryCommandPersistencePort
import com.gijun.commerce.catalog.application.port.outbound.persistence.ProductCommandPersistencePort
import com.gijun.commerce.catalog.domain.category.exception.CategoryNotFoundException
import com.gijun.commerce.catalog.domain.product.exception.ProductNotFoundException
import com.gijun.commerce.catalog.domain.product.model.ProductModel
import com.gijun.commerce.shared.application.port.outbound.TransactionPort
import java.time.Clock
import org.springframework.stereotype.Service

@Service
class ProductCommandHandler(
    private val transactions: TransactionPort,
    private val categories: CategoryCommandPersistencePort,
    private val products: ProductCommandPersistencePort,
    private val messages: ProductMessagePort,
    private val clock: Clock,
) : CreateProductUseCase,
    PublishProductUseCase {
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

    override suspend fun publishProduct(command: PublishProductCommand): PublishProductResult =
        transactions.write {
            val product =
                products.findByIdForUpdate(command.productId) ?: throw ProductNotFoundException(command.productId.value)
            if (product.isPublished) {
                PublishProductResult.from(product)
            } else {
                val category =
                    categories.findByIdForShare(product.categoryId) ?: throw CategoryNotFoundException(product.categoryId.value)
                val published = product.publish(category = category, publishedAt = clock.instant(), publishedBy = command.actorId)
                check(products.markPublished(published)) { "잠근 DRAFT 상품을 공개로 바꾸지 못했다: ${published.productId}" }
                messages.productPublished(published)
                PublishProductResult.from(published)
            }
        }
}
