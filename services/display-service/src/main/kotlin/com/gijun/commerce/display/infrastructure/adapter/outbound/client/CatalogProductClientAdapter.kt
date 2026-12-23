package com.gijun.commerce.display.infrastructure.adapter.outbound.client

import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.display.application.dto.result.CatalogProductPageResult
import com.gijun.commerce.display.application.port.outbound.client.CatalogProductClientPort
import com.gijun.commerce.display.domain.productcopy.model.ProductCopyModel
import com.gijun.commerce.shared.infrastructure.kafka.InfrastructureUnavailableException
import feign.FeignException
import java.time.Instant
import java.time.format.DateTimeParseException
import org.springframework.cloud.client.circuitbreaker.NoFallbackAvailableException

class CatalogProductClientAdapter(
    private val http: CatalogProductHttpClient,
) : CatalogProductClientPort {
    override fun fetchPublishedProducts(
        size: Int,
        cursor: String?,
    ): CatalogProductPageResult {
        val page = fetching { http.listProducts(size, cursor) }.data ?: throw unreadable("data 가 없다")
        val items = page.items ?: throw unreadable("items 가 없다")
        return CatalogProductPageResult(items.map(::copyOf), page.nextCursor?.also { require(it.isNotEmpty()) { "빈 커서다" } })
    }

    private fun fetching(request: () -> CatalogProductPageEnvelope): CatalogProductPageEnvelope =
        try {
            request()
        } catch (e: NoFallbackAvailableException) {
            val cause = e.cause ?: throw e
            if (cause is FeignException.FeignClientException) throw cause
            throw InfrastructureUnavailableException("catalog 에서 상품을 받지 못했다", cause)
        }

    private fun copyOf(row: CatalogProductResponse): ProductCopyModel =
        try {
            ProductCopyModel(
                productId = ProductId(requireNotNull(row.productId) { "productId 가 없다" }),
                categoryId = row.categoryId?.let(::CategoryId),
                name = requireNotNull(row.name) { "name 이 없다" },
                price = Money(requireNotNull(row.price) { "price 가 없다" }),
                imageUrl = row.imageUrl?.let(::ImageUrl),
                publishedAt = Instant.parse(requireNotNull(row.publishedAt) { "publishedAt 이 없다" }),
            )
        } catch (e: IllegalArgumentException) {
            throw unreadable("상품 행을 읽을 수 없다: productId=${row.productId}", e)
        } catch (e: DateTimeParseException) {
            throw unreadable("상품 행의 공개 시각을 읽을 수 없다: productId=${row.productId}", e)
        }

    private fun unreadable(
        message: String,
        cause: Throwable? = null,
    ) = InfrastructureUnavailableException("catalog 의 응답을 읽을 수 없다: $message", cause)
}
